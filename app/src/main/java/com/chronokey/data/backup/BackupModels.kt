package com.chronokey.data.backup

/**
 * 备份包结构。
 *
 * 安全约束：
 * - secretCipher 保持原密文，备份中不解密
 * - passkey 仅含元信息，不含私钥
 * - ssh_fido 仅公钥与策略，不含私钥
 * - hw_key 为纯台账数据
 *
 * JSON 编解码见 [BackupCodec]，使用系统 org.json。
 */
data class BackupPackage(
    val version: Int = 2,
    val exportedAt: Long,
    val totp: List<BackupTotp>,
    val passkey: List<BackupPasskey>,
    val sshFido: List<BackupSshFido> = emptyList(),
    val hwKey: List<BackupHwKey> = emptyList()
)

data class BackupTotp(
    val issuer: String,
    val account: String,
    val secretCipher: String,
    val period: Int,
    val digits: Int,
    val algorithm: String,
    val createdAt: Long,
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val type: String = "TOTP",
    val tags: String = "",
    val lastUsedAt: Long = 0L,
    val counter: Long = 0L
)

data class BackupPasskey(
    val rpId: String,
    val rpName: String,
    val account: String,
    val credentialId: String,
    val createdAt: Long,
    val lastUsedAt: Long = 0L,
    val tags: String = "",
    val source: String = "SYSTEM",
    val rawPayload: String = ""
)

data class BackupSshFido(
    val label: String,
    val publicKey: String,
    val application: String,
    val pinPolicy: String,
    val touchPolicy: String,
    val deviceId: String,
    val tags: String,
    val note: String,
    val createdAt: Long,
    val lastUsedAt: Long = 0L
)

data class BackupHwKey(
    val model: String,
    val serial: String,
    val boundSite: String,
    val location: String,
    val recoveryCodes: String,
    val rotateAt: Long,
    val note: String,
    val tags: String,
    val lost: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)