package com.chronokey.data

import com.chronokey.data.local.PasskeyDao
import com.chronokey.data.local.PasskeyItem
import kotlinx.coroutines.flow.Flow

/**
 * Passkey 仓库层。
 *
 * 只管理元信息与扫码原文；私钥由系统 CredentialManager 托管，绝不经过这里。
 */
class PasskeyRepository(private val dao: PasskeyDao) {

    fun observeAll(): Flow<List<PasskeyItem>> = dao.observeAll()

    suspend fun getAllOnce(): List<PasskeyItem> = dao.getAll()

    suspend fun add(
        rpId: String,
        rpName: String,
        account: String,
        credentialId: String,
        tags: String = "",
        source: String = PasskeyItem.SOURCE_SYSTEM,
        rawPayload: String = ""
    ): Long = dao.insert(
        PasskeyItem(
            rpId = rpId,
            rpName = rpName,
            account = account,
            credentialId = credentialId,
            tags = tags,
            source = source,
            rawPayload = rawPayload
        )
    )

    suspend fun findByCredentialId(credentialId: String): PasskeyItem? =
        dao.findByCredentialId(credentialId)

    suspend fun markUsed(item: PasskeyItem, at: Long = System.currentTimeMillis()) =
        dao.update(item.copy(lastUsedAt = at))

    suspend fun delete(item: PasskeyItem) = dao.delete(item)
}