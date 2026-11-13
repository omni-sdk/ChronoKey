package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * TotpItem —— OTP 凭据实体（schema v5）。
 *
 * type 取值：TOTP / HOTP / STEAM
 * - TOTP：时间步长，period 生效
 * - HOTP：计数器 counter 生效，每使用一次由上层 +1
 * - STEAM：Steam 字符集，period 生效，digits 固定 5
 *
 * secret 始终为密文；v2 起新增字段全部带默认值，迁移不重写旧行。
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
    val lastUsedAt: Long = 0L,
    val counter: Long = 0L
) {
    companion object {
        const val TYPE_TOTP = "TOTP"
        const val TYPE_HOTP = "HOTP"
        const val TYPE_STEAM = "STEAM"
        const val TYPE_PASSKEY = "PASSKEY"

        val OTP_TYPES = listOf(TYPE_TOTP, TYPE_HOTP, TYPE_STEAM)
    }
}