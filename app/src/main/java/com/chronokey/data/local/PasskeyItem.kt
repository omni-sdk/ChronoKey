package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * PasskeyItem —— 通行密钥元信息实体（schema v2 新增）。
 *
 * 安全约束：
 * - 私钥由 Android CredentialManager / Keystore 托管，绝不落库
 * - 本表仅保存展示用元信息：RP、账号、credentialId 引用、时间戳、标签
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
    val tags: String = ""
)