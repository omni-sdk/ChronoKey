package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * PasskeyItem —— 通行密钥 / 扫码凭据元信息实体（schema v4）。
 *
 * 安全约束：
 * - 私钥由 Android CredentialManager / Keystore 托管，绝不落库
 * - 本表仅保存展示用元信息与扫码原始内容
 *
 * source 取值：
 * - SYSTEM：系统 CredentialManager 真实注册后回填
 * - SCAN_LOG：扫码识别后登记，rawPayload 保存二维码原始文本
 */
@Entity(tableName = "passkey_items")
data class PasskeyItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rpId: String,
    val rpName: String,
    val account: String,
    val credentialId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = 0L,
    val tags: String = "",
    val source: String = SOURCE_SYSTEM,
    val rawPayload: String = ""
) {
    companion object {
        const val SOURCE_SYSTEM = "SYSTEM"
        const val SOURCE_SCAN_LOG = "SCAN_LOG"
    }
}