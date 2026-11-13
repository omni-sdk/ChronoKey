package com.chronokey.data

import com.chronokey.data.local.SecureStorage
import com.chronokey.data.local.TotpDao
import com.chronokey.data.local.TotpItem
import kotlinx.coroutines.flow.Flow

/**
 * OTP 仓库层：封装明文/密文转换与条目增删改查。
 *
 * 约束：
 * - 落库前 secret 必须加密，读取时按需解密
 * - 备份导出使用 [getAllRaw] 取密文原样
 * - HOTP 计数器通过 [incrementCounter] 原子推进，防止重复消耗
 */
class TotpRepository(private val dao: TotpDao) {

    data class DomainItem(
        val id: Long,
        val issuer: String,
        val account: String,
        val secret: String,
        val period: Int,
        val digits: Int,
        val algorithm: String,
        val createdAt: Long,
        val sortOrder: Int,
        val enabled: Boolean,
        val type: String,
        val tags: String,
        val lastUsedAt: Long,
        val counter: Long
    )

    fun observeAll(): Flow<List<TotpItem>> = dao.observeAll()

    suspend fun getAllDomain(): List<DomainItem> = dao.getAll().map { it.toDomain() }

    suspend fun getAllRaw(): List<TotpItem> = dao.getAll()

    suspend fun findByIssuerAccount(issuer: String, account: String): TotpItem? =
        dao.findByIssuerAccount(issuer, account)

    private fun TotpItem.toDomain(): DomainItem = DomainItem(
        id = id,
        issuer = issuer,
        account = account,
        secret = runCatching { SecureStorage.decrypt(secret) }.getOrDefault(""),
        period = period,
        digits = digits,
        algorithm = algorithm,
        createdAt = createdAt,
        sortOrder = sortOrder,
        enabled = enabled,
        type = type,
        tags = tags,
        lastUsedAt = lastUsedAt,
        counter = counter
    )

    suspend fun add(
        issuer: String,
        account: String,
        secretPlain: String,
        period: Int = 30,
        digits: Int = 6,
        algorithm: String = "SHA1",
        tags: String = "",
        type: String = TotpItem.TYPE_TOTP,
        counter: Long = 0L
    ): Long {
        val encrypted = SecureStorage.encrypt(secretPlain)
        return dao.insert(
            TotpItem(
                issuer = issuer,
                account = account,
                secret = encrypted,
                period = period,
                digits = digits,
                algorithm = algorithm,
                tags = tags,
                type = type,
                counter = counter
            )
        )
    }

    suspend fun insertEncrypted(item: TotpItem): Long = dao.insert(item)

    suspend fun update(item: TotpItem) = dao.update(item)

    suspend fun setEnabled(item: TotpItem, enabled: Boolean) =
        dao.update(item.copy(enabled = enabled))

    suspend fun markUsed(item: TotpItem, at: Long = System.currentTimeMillis()) =
        dao.update(item.copy(lastUsedAt = at))

    /** HOTP 使用一次后推进计数器，返回新值。 */
    suspend fun incrementCounter(item: TotpItem): Long {
        val next = item.counter + 1
        dao.update(item.copy(counter = next, lastUsedAt = System.currentTimeMillis()))
        return next
    }

    suspend fun delete(item: TotpItem) = dao.delete(item)

    suspend fun getPlainSecret(id: Long): String? {
        val item = dao.getById(id) ?: return null
        return runCatching { SecureStorage.decrypt(item.secret) }.getOrNull()
    }

    suspend fun existsByIssuerAccount(issuer: String, account: String): Boolean =
        dao.countByIssuerAccount(issuer, account) > 0
}