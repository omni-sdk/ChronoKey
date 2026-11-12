package com.chronokey.data

import com.chronokey.data.local.SecureStorage
import com.chronokey.data.local.TotpDao
import com.chronokey.data.local.TotpItem
import kotlinx.coroutines.flow.Flow

/**
 * 仓库层：封装明文/密文转换。
 * 对外提供的 UI 模型 secret 为明文，但落库始终加密。
 */
class TotpRepository(private val dao: TotpDao) {

    data class DomainItem(
        val id: Long,
        val issuer: String,
        val account: String,
        val secret: String,     // 明文（仅内存中使用）
        val period: Int,
        val digits: Int,
        val algorithm: String,
        val createdAt: Long,
        val sortOrder: Int
    )

    fun observeAll(): Flow<List<TotpItem>> = dao.observeAll()

    suspend fun getAllDomain(): List<DomainItem> =
        dao.getAll().map { it.toDomain() }

    private fun TotpItem.toDomain(): DomainItem = DomainItem(
        id = id,
        issuer = issuer,
        account = account,
        secret = runCatching { SecureStorage.decrypt(secret) }.getOrDefault(""),
        period = period,
        digits = digits,
        algorithm = algorithm,
        createdAt = createdAt,
        sortOrder = sortOrder
    )

    suspend fun add(
        issuer: String,
        account: String,
        secretPlain: String,
        period: Int = 30,
        digits: Int = 6,
        algorithm: String = "SHA1"
    ): Long {
        val encrypted = SecureStorage.encrypt(secretPlain)
        return dao.insert(
            TotpItem(
                issuer = issuer,
                account = account,
                secret = encrypted,
                period = period,
                digits = digits,
                algorithm = algorithm
            )
        )
    }

    suspend fun delete(item: TotpItem) = dao.delete(item)

    suspend fun getPlainSecret(id: Long): String? {
        val item = dao.getById(id) ?: return null
        return runCatching { SecureStorage.decrypt(item.secret) }.getOrNull()
    }
}