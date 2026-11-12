package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * TotpItem —— 令牌实体。
 * secret 字段为密文（Base64 编码后的 AES-GCM 密文），禁止明文入库。
 */
@Entity(tableName = "totp_items")
data class TotpItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuer: String,
    val account: String,
    val secret: String,           // 密文
    val period: Int = 30,
    val digits: Int = 6,
    val algorithm: String = "SHA1",
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)