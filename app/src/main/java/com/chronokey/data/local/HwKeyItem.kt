package com.chronokey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * HwKeyItem —— 硬件安全密钥台账（schema v5 新增）。
 *
 * 记录实体密钥的型号、序列号、绑定站点、存放位置、恢复码与轮换日期，
 * 仅用于资产管理，不参与签名。
 */
@Entity(tableName = "hw_key_items")
data class HwKeyItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val model: String,
    val serial: String = "",
    val boundSite: String = "",
    val location: String = "",
    val recoveryCodes: String = "",
    val rotateAt: Long = 0L,
    val note: String = "",
    val tags: String = "",
    val lost: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)