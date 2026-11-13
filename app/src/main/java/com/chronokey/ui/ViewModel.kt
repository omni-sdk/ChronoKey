package com.chronokey.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chronokey.data.PasskeyRepository
import com.chronokey.data.TotpRepository
import com.chronokey.data.local.AppDatabase
import com.chronokey.data.local.MigrationFailedException
import com.chronokey.data.local.PasskeyItem
import com.chronokey.data.local.TotpItem
import com.chronokey.domain.TotpEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TokenUi(
    val item: TotpItem,
    val plainSecret: String,
    val code: String,
    val remaining: Int,
    val progress: Float
)

data class HomeUiState(
    val tokens: List<TokenUi> = emptyList(),
    val passkeys: List<PasskeyItem> = emptyList(),
    val query: String = "",
    val loading: Boolean = true,
    val fatalError: String? = null
) {
    val filtered: List<TokenUi>
        get() = if (query.isBlank()) tokens else tokens.filter {
            it.item.issuer.contains(query, true) ||
                it.item.account.contains(query, true) ||
                it.item.tags.contains(query, true)
        }

    val filteredPasskeys: List<PasskeyItem>
        get() = if (query.isBlank()) passkeys else passkeys.filter {
            it.rpName.contains(query, true) ||
                it.rpId.contains(query, true) ||
                it.account.contains(query, true) ||
                it.tags.contains(query, true)
        }

    val isEmpty: Boolean get() = filtered.isEmpty() && filteredPasskeys.isEmpty()
}

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val db: AppDatabase? = runCatching { AppDatabase.get(app) }
        .onFailure { if (it is MigrationFailedException) initError = it.message }
        .getOrNull()

    private var initError: String? = null
    private val repo = db?.let { TotpRepository(it.totpDao()) }
    private val passkeyRepo = db?.let { PasskeyRepository(it.passkeyDao()) }

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var plainSecretCache: Map<Long, String> = emptyMap()

    init {
        if (repo == null) {
            _uiState.update { it.copy(loading = false, fatalError = initError ?: "数据库不可用") }
        } else {
            viewModelScope.launch {
                repo.observeAll().collect { items -> refreshPlainSecrets(items) }
            }
            viewModelScope.launch {
                passkeyRepo?.observeAll()?.collect { list ->
                    _uiState.update { it.copy(passkeys = list) }
                }
            }
            startTicker()
        }
    }

    private suspend fun refreshPlainSecrets(items: List<TotpItem>) {
        val map = items.associate { it.id to repo?.getPlainSecret(it.id).orEmpty() }
        plainSecretCache = map
        _uiState.update { it.copy(tokens = buildTokens(items), loading = false) }
    }

    private fun buildTokens(items: List<TotpItem>): List<TokenUi> {
        val now = System.currentTimeMillis() / 1000
        return items.map { item ->
            val secret = plainSecretCache[item.id].orEmpty()
            val code = if (item.enabled && secret.isNotEmpty()) {
                runCatching {
                    TotpEngine.generate(secret, now, item.period, item.digits, item.algorithm)
                }.getOrDefault("------")
            } else "------"
            TokenUi(
                item = item,
                plainSecret = secret,
                code = code,
                remaining = TotpEngine.remainingSeconds(item.period, now),
                progress = TotpEngine.progress(item.period, now)
            )
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                val items = _uiState.value.tokens.map { it.item }
                if (items.isNotEmpty()) {
                    _uiState.update { it.copy(tokens = buildTokens(items)) }
                }
            }
        }
    }

    /** 按 id 从当前列表取 Passkey 条目，供详情页使用。 */
    fun findPasskey(id: Long): PasskeyItem? =
        _uiState.value.passkeys.firstOrNull { it.id == id }

    fun setQuery(q: String) = _uiState.update { it.copy(query = q) }

    fun addToken(issuer: String, account: String, secret: String, period: Int, digits: Int, algorithm: String, tags: String = "") {
        viewModelScope.launch { repo?.add(issuer, account, secret, period, digits, algorithm, tags) }
    }

    fun addPasskey(rpId: String, rpName: String, account: String, credentialId: String) {
        viewModelScope.launch {
            passkeyRepo?.add(rpId, rpName, account, credentialId, source = PasskeyItem.SOURCE_SYSTEM)
        }
    }

    fun addScannedPasskey(
        rpName: String,
        rpId: String,
        account: String,
        tags: String,
        rawPayload: String
    ) {
        viewModelScope.launch {
            passkeyRepo?.add(
                rpId = rpId,
                rpName = rpName,
                account = account,
                credentialId = "scan-${System.currentTimeMillis()}",
                tags = tags,
                source = PasskeyItem.SOURCE_SCAN_LOG,
                rawPayload = rawPayload
            )
        }
    }

    fun updateToken(item: TotpItem) {
        viewModelScope.launch { repo?.update(item) }
    }

    fun setEnabled(item: TotpItem, enabled: Boolean) {
        viewModelScope.launch { repo?.setEnabled(item, enabled) }
    }

    fun deleteToken(item: TotpItem) {
        viewModelScope.launch { repo?.delete(item) }
    }

    fun deletePasskey(item: PasskeyItem) {
        viewModelScope.launch { passkeyRepo?.delete(item) }
    }

    fun markUsed(item: TotpItem) {
        viewModelScope.launch { repo?.markUsed(item) }
    }
}