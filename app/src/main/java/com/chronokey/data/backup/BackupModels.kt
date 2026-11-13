package com.chronokey.data.backup

/**
 * 备份包结构。
 *
 * 安全约束：
 * - secretCipher 保持原密文，备份中不解密
 * - passkey 仅含元信息，不含私钥（私钥由系统托管，无法导出）
 *
 * JSON 编解码见 [BackupCodec]，使用系统 org.json，不引入额外序列化依赖。
 */
data class BackupPackage(
    val version: Int = 1,
    val exportedAt: Long,
    val totp: List<BackupTotp>,
    val passkey: List<BackupPasskey>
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
    val tags: String = "",
    val lastUsedAt: Long = 0L
)

data class BackupPasskey(
    val rpId: String,
    val rpName: String,
    val account: String,
    val credentialId: String,
    val createdAt: Long,
    val lastUsedAt: Long = 0L,
    val tags: String = ""
)