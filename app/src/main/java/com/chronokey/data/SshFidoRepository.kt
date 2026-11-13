package com.chronokey.data

import com.chronokey.data.local.SshFidoDao
import com.chronokey.data.local.SshFidoItem
import kotlinx.coroutines.flow.Flow

/**
 * SSH-FIDO 凭据仓库。仅存档公钥与策略，不生成私钥。
 */
class SshFidoRepository(private val dao: SshFidoDao) {

    fun observeAll(): Flow<List<SshFidoItem>> = dao.observeAll()

    suspend fun getAllOnce(): List<SshFidoItem> = dao.getAll()

    suspend fun add(
        label: String,
        publicKey: String,
        application: String,
        pinPolicy: String,
        touchPolicy: String,
        deviceId: String,
        tags: String,
        note: String
    ): Long = dao.insert(
        SshFidoItem(
            label = label,
            publicKey = publicKey,
            application = application.ifBlank { "ssh:" },
            pinPolicy = pinPolicy,
            touchPolicy = touchPolicy,
            deviceId = deviceId,
            tags = tags,
            note = note
        )
    )

    suspend fun update(item: SshFidoItem) = dao.update(item)

    suspend fun delete(item: SshFidoItem) = dao.delete(item)

    suspend fun markUsed(item: SshFidoItem, at: Long = System.currentTimeMillis()) =
        dao.update(item.copy(lastUsedAt = at))
}