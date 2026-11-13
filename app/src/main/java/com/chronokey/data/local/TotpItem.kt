package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * TotpItem —— TOTP 令牌实体（schema v2）。
 *
 * 兼容说明：
 * - v1 已有字段：id、issuer、account、secret、period、digits、algorithm、createdAt、sortOrder
 * - v2 新增字段全部带默认值，迁移时通过 ALTER TABLE ADD COLUMN DEFAULT 补齐，不重写旧行
 * - secret 字段始终为密文（base64(iv):base64(cipherText)），密钥别名 chronokey_secret_key 不变
 */
@Entity(tableName = "totp_items")
data class TotpItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuer: String,
    val account: String,
    val secret: String,
    val period: Int = 30,
    val digits: Int = 6,
    val algorithm: String = "SHA1",
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val type: String = TYPE_TOTP,
    val tags: String = "",
    val lastUsedAt: Long = 0L
) {
    companion object {
        const val TYPE_TOTP = "TOTP"
        const val TYPE_PASSKEY = "PASSKEY"
    }
}