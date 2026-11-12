package com.chronokey.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chronokey.data.TotpRepository
import com.chronokey.data.local.AppDatabase
import com.chronokey.data.local.TotpItem
import com.chronokey.domain.TotpEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TokenUi(
    val item: TotpItem,
    val plainSecret: String,
    val code: String,
    val remaining: Int,
    val progress: Float
)

data class HomeUiState(
    val tokens: List<TokenUi> = emptyList(),
    val loading: Boolean = true
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TotpRepository(AppDatabase.get(app).totpDao())

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var plainSecretCache: Map<Long, String> = emptyMap()

    init {
        viewModelScope.launch {
            repo.observeAll().collectLatest { items ->
                refreshPlainSecrets(items)
            }
        }
        startTicker()
    }

    private suspend fun refreshPlainSecrets(items: List<TotpItem>) {
        val map = mutableMapOf<Long, String>()
        for (item in items) {
            val plain = repo.getPlainSecret(item.id).orEmpty()
            map[item.id] = plain
        }
        plainSecretCache = map
        _uiState.update { it.copy(tokens = buildTokens(items), loading = false) }
    }

    private fun buildTokens(items: List<TotpItem>): List<TokenUi> {
        val now = System.currentTimeMillis() / 1000
        return items.map { item ->
            val secret = plainSecretCache[item.id].orEmpty()
            val code = if (secret.isNotEmpty()) {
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

    fun addToken(issuer: String, account: String, secret: String, period: Int, digits: Int, algorithm: String) {
        viewModelScope.launch {
            repo.add(issuer, account, secret, period, digits, algorithm)
        }
    }

    fun deleteToken(item: TotpItem) {
        viewModelScope.launch {
            repo.delete(item)
        }
    }
}