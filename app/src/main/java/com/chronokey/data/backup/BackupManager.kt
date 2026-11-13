package com.chronokey.data.backup

import android.content.Context
import android.net.Uri
import com.chronokey.data.HwKeyRepository
import com.chronokey.data.PasskeyRepository
import com.chronokey.data.SshFidoRepository
import com.chronokey.data.TotpRepository
import com.chronokey.data.local.HwKeyItem
import com.chronokey.data.local.TotpItem
import com.chronokey.util.LocalLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 备份导出/导入。
 *
 * 文件格式：MAGIC(4) + version(1) + salt(16) + iv(12) + cipherText
 * - 明文 JSON 由 [BackupCodec] 生成，再用密码经 PBKDF2-HMAC-SHA256 派生的密钥做 AES-256-GCM 加密
 * - secret 以密文原样导出，备份过程不解密
 * - passkey / ssh_fido / hw_key 均不含私钥，只有元信息
 * - 导入冲突由 [ConflictResolver] 决定，不静默覆盖
 */
class BackupManager(
    private val context: Context,
    private val totpRepo: TotpRepository,
    private val passkeyRepo: PasskeyRepository,
    private val sshRepo: SshFidoRepository,
    private val hwRepo: HwKeyRepository
) {

    enum class ConflictChoice { KEEP_OLD, USE_NEW, KEEP_BOTH }

    fun interface ConflictResolver {
        suspend fun resolve(existingIssuer: String, existingAccount: String): ConflictChoice
    }

    data class ImportResult(
        val added: Int,
        val skipped: Int,
        val replaced: Int,
        val duplicated: Int,
        val passkeyAdded: Int,
        val passkeySkipped: Int,
        val sshAdded: Int,
        val hwAdded: Int
    )

    suspend fun export(uri: Uri, password: CharArray): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawTotp = totpRepo.getAllRaw()
            val rawPasskey = passkeyRepo.getAllOnce()
            val rawSsh = sshRepo.getAllOnce()
            val rawHw = hwRepo.getAllOnce()

            val pkg = BackupPackage(
                exportedAt = System.currentTimeMillis(),
                totp = rawTotp.map { it.toBackup() },
                passkey = rawPasskey.map {
                    BackupPasskey(
                        rpId = it.rpId, rpName = it.rpName, account = it.account,
                        credentialId = it.credentialId, createdAt = it.createdAt,
                        lastUsedAt = it.lastUsedAt, tags = it.tags,
                        source = it.source, rawPayload = it.rawPayload
                    )
                },
                sshFido = rawSsh.map {
                    BackupSshFido(
                        label = it.label, publicKey = it.publicKey, application = it.application,
                        pinPolicy = it.pinPolicy, touchPolicy = it.touchPolicy, deviceId = it.deviceId,
                        tags = it.tags, note = it.note, createdAt = it.createdAt, lastUsedAt = it.lastUsedAt
                    )
                },
                hwKey = rawHw.map {
                    BackupHwKey(
                        model = it.model, serial = it.serial, boundSite = it.boundSite,
                        location = it.location, recoveryCodes = it.recoveryCodes, rotateAt = it.rotateAt,
                        note = it.note, tags = it.tags, lost = it.lost,
                        createdAt = it.createdAt, updatedAt = it.updatedAt
                    )
                }
            )
            val plain = BackupCodec.encode(pkg).toByteArray(Charsets.UTF_8)
            val bytes = encrypt(plain, password)
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("无法打开输出流")
            LocalLogger.log(
                context, "BACKUP_EXPORT",
                "totp=${rawTotp.size} pk=${rawPasskey.size} ssh=${rawSsh.size} hw=${rawHw.size}"
            )
            rawTotp.size + rawPasskey.size + rawSsh.size + rawHw.size
        }.onFailure { LocalLogger.log(context, "BACKUP_EXPORT_FAIL", it.javaClass.simpleName) }
    }

    suspend fun import(
        uri: Uri,
        password: CharArray,
        resolver: ConflictResolver
    ): Result<ImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取文件")
            val plain = decrypt(raw, password)
            val pkg = BackupCodec.decode(String(plain, Charsets.UTF_8))

            var added = 0
            var skipped = 0
            var replaced = 0
            var duplicated = 0

            pkg.totp.forEach { t ->
                val existing = totpRepo.findByIssuerAccount(t.issuer, t.account)
                if (existing == null) {
                    totpRepo.insertEncrypted(t.toEntity())
                    added++
                } else {
                    when (resolver.resolve(t.issuer, t.account)) {
                        ConflictChoice.KEEP_OLD -> skipped++
                        ConflictChoice.USE_NEW -> {
                            totpRepo.update(
                                existing.copy(
                                    secret = t.secretCipher,
                                    period = t.period,
                                    digits = t.digits,
                                    algorithm = t.algorithm,
                                    enabled = t.enabled,
                                    type = t.type,
                                    tags = t.tags,
                                    counter = t.counter
                                )
                            )
                            replaced++
                        }
                        ConflictChoice.KEEP_BOTH -> {
                            totpRepo.insertEncrypted(t.toEntity(accountSuffix = "-副本"))
                            duplicated++
                        }
                    }
                }
            }

            var passkeyAdded = 0
            var passkeySkipped = 0
            pkg.passkey.forEach { p ->
                if (passkeyRepo.findByCredentialId(p.credentialId) == null) {
                    passkeyRepo.add(
                        rpId = p.rpId, rpName = p.rpName, account = p.account,
                        credentialId = p.credentialId, tags = p.tags,
                        source = p.source, rawPayload = p.rawPayload
                    )
                    passkeyAdded++
                } else {
                    passkeySkipped++
                }
            }

            var sshAdded = 0
            pkg.sshFido.forEach { s ->
                val exists = sshRepo.getAllOnce().any { it.publicKey == s.publicKey }
                if (!exists) {
                    sshRepo.add(
                        s.label, s.publicKey, s.application, s.pinPolicy,
                        s.touchPolicy, s.deviceId, s.tags, s.note
                    )
                    sshAdded++
                }
            }

            var hwAdded = 0
            pkg.hwKey.forEach { k ->
                val exists = hwRepo.getAllOnce().any { it.serial == k.serial && k.serial.isNotBlank() }
                if (!exists) {
                    hwRepo.add(
                        k.model, k.serial, k.boundSite, k.location,
                        k.recoveryCodes, k.rotateAt, k.note, k.tags
                    )
                    hwAdded++
                }
            }

            LocalLogger.log(
                context, "BACKUP_IMPORT",
                "totp+$added skip=$skipped rep=$replaced dup=$duplicated pk=$passkeyAdded ssh=$sshAdded hw=$hwAdded"
            )
            ImportResult(added, skipped, replaced, duplicated, passkeyAdded, passkeySkipped, sshAdded, hwAdded)
        }.onFailure { LocalLogger.log(context, "BACKUP_IMPORT_FAIL", it.javaClass.simpleName) }
    }

    private fun TotpItem.toBackup() = BackupTotp(
        issuer = issuer,
        account = account,
        secretCipher = secret,
        period = period,
        digits = digits,
        algorithm = algorithm,
        createdAt = createdAt,
        sortOrder = sortOrder,
        enabled = enabled,
        type = type,
        tags = tags,
        lastUsedAt = lastUsedAt,
        counter = counter
    )

    private fun BackupTotp.toEntity(accountSuffix: String = "") = TotpItem(
        issuer = issuer,
        account = account + accountSuffix,
        secret = secretCipher,
        period = period,
        digits = digits,
        algorithm = algorithm,
        createdAt = if (accountSuffix.isEmpty()) createdAt else System.currentTimeMillis(),
        sortOrder = sortOrder,
        enabled = enabled,
        type = type,
        tags = tags,
        lastUsedAt = lastUsedAt,
        counter = counter
    )

    private fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ct = cipher.doFinal(plain)
        return MAGIC + byteArrayOf(FORMAT_VERSION) + salt + iv + ct
    }

    private fun decrypt(raw: ByteArray, password: CharArray): ByteArray {
        require(raw.size > MAGIC.size + 1 + 16 + 12) { "文件格式不正确" }
        require(raw.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) { "不是 ChronoKey 备份文件" }
        require(raw[MAGIC.size] == FORMAT_VERSION) { "备份格式版本不支持" }
        var p = MAGIC.size + 1
        val salt = raw.copyOfRange(p, p + 16); p += 16
        val iv = raw.copyOfRange(p, p + 12); p += 12
        val ct = raw.copyOfRange(p, raw.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private companion object {
        val MAGIC = byteArrayOf(0x43, 0x4B, 0x42, 0x31)
        const val FORMAT_VERSION: Byte = 1
    }
}