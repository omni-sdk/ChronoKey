package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * SshFidoItem —— OpenSSH FIDO (sk) 凭据存档（schema v5 新增）。
 *
 * 仅存档公钥与策略元信息，不生成、不保存私钥。
 */
@Entity(tableName = "ssh_fido_items")
data class SshFidoItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val publicKey: String,
    val application: String = "ssh:",
    val pinPolicy: String = "once",
    val touchPolicy: String = "always",
    val deviceId: String = "",
    val tags: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = 0L
) {
    companion object {
        val PIN_POLICIES = listOf("never", "once", "always")
        val TOUCH_POLICIES = listOf("never", "always", "cached")
    }
}