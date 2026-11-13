package com.chronokey.data

import com.chronokey.data.local.HwKeyDao
import com.chronokey.data.local.HwKeyItem
import kotlinx.coroutines.flow.Flow

/**
 * 硬件安全密钥台账仓库。仅资产管理，不参与签名。
 */
class HwKeyRepository(private val dao: HwKeyDao) {

    fun observeAll(): Flow<List<HwKeyItem>> = dao.observeAll()

    suspend fun getAllOnce(): List<HwKeyItem> = dao.getAll()

    suspend fun add(
        model: String,
        serial: String,
        boundSite: String,
        location: String,
        recoveryCodes: String,
        rotateAt: Long,
        note: String,
        tags: String
    ): Long = dao.insert(
        HwKeyItem(
            model = model,
            serial = serial,
            boundSite = boundSite,
            location = location,
            recoveryCodes = recoveryCodes,
            rotateAt = rotateAt,
            note = note,
            tags = tags
        )
    )

    suspend fun update(item: HwKeyItem) =
        dao.update(item.copy(updatedAt = System.currentTimeMillis()))

    suspend fun delete(item: HwKeyItem) = dao.delete(item)
}