package com.chronokey.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chronokey.data.HwKeyRepository
import com.chronokey.data.PasskeyRepository
import com.chronokey.data.SshFidoRepository
import com.chronokey.data.TotpRepository
import com.chronokey.data.local.AppDatabase
import com.chronokey.data.local.HwKeyItem
import com.chronokey.data.local.MigrationFailedException
import com.chronokey.data.local.PasskeyItem
import com.chronokey.data.local.SshFidoItem
import com.chronokey.data.local.TotpItem
import com.chronokey.domain.HealthChecker
import com.chronokey.domain.OtpCodeEngine
import com.chronokey.security.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TokenUi(
    val item: TotpItem,
    val plainSecret: String,
    val code: String,
    val displayCode: String,
    val remaining: Int,
    val progress: Float
)

data class HomeUiState(
    val tokens: List<TokenUi> = emptyList(),
    val passkeys: List<PasskeyItem> = emptyList(),
    val sshKeys: List<SshFidoItem> = emptyList(),
    val hwKeys: List<HwKeyItem> = emptyList(),
    val issues: List<HealthChecker.Issue> = emptyList(),
    val query: String = "",
    val hideCodes: Boolean = false,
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

    val filteredSsh: List<SshFidoItem>
        get() = if (query.isBlank()) sshKeys else sshKeys.filter {
            it.label.contains(query, true) ||
                it.publicKey.contains(query, true) ||
                it.tags.contains(query, true)
        }

    val filteredHw: List<HwKeyItem>
        get() = if (query.isBlank()) hwKeys else hwKeys.filter {
            it.model.contains(query, true) ||
                it.serial.contains(query, true) ||
                it.boundSite.contains(query, true) ||
                it.tags.contains(query, true)
        }

    val isEmpty: Boolean
        get() = filtered.isEmpty() && filteredPasskeys.isEmpty() &&
            filteredSsh.isEmpty() && filteredHw.isEmpty()
}

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val db: AppDatabase? = runCatching { AppDatabase.get(app) }
        .onFailure { if (it is MigrationFailedException) initError = it.message }
        .getOrNull()

    private var initError: String? = null
    private val repo = db?.let { TotpRepository(it.totpDao()) }
    private val passkeyRepo = db?.let { PasskeyRepository(it.passkeyDao()) }
    private val sshRepo = db?.let { SshFidoRepository(it.sshFidoDao()) }
    private val hwRepo = db?.let { HwKeyRepository(it.hwKeyDao()) }

    private val _uiState = MutableStateFlow(
        HomeUiState(hideCodes = Settings.isHideCodesEnabled(app))
    )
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
            viewModelScope.launch {
                sshRepo?.observeAll()?.collect { list ->
                    _uiState.update { it.copy(sshKeys = list) }
                }
            }
            viewModelScope.launch {
                hwRepo?.observeAll()?.collect { list ->
                    _uiState.update { it.copy(hwKeys = list) }
                }
            }
            startTicker()
        }
    }

    private suspend fun refreshPlainSecrets(items: List<TotpItem>) {
        val map = items.associate { it.id to repo?.getPlainSecret(it.id).orEmpty() }
        plainSecretCache = map
        _uiState.update {
            it.copy(
                tokens = buildTokens(items),
                loading = false,
                issues = HealthChecker.check(items, it.hwKeys)
            )
        }
    }

    private fun buildTokens(items: List<TotpItem>): List<TokenUi> {
        val now = System.currentTimeMillis() / 1000
        val hide = _uiState.value.hideCodes
        return items.map { item ->
            val secret = plainSecretCache[item.id].orEmpty()
            val result = if (item.enabled && secret.isNotEmpty()) {
                OtpCodeEngine.compute(
                    type = item.type,
                    secret = secret,
                    period = item.period,
                    digits = item.digits,
                    algorithm = item.algorithm,
                    counter = item.counter,
                    nowSeconds = now
                )
            } else {
                OtpCodeEngine.Result(
                    code = if (item.type == TotpItem.TYPE_STEAM) "-----" else "------",
                    remaining = 0,
                    progress = 0f
                )
            }
            val masked = when (item.type) {
                TotpItem.TYPE_STEAM -> "•••••"
                else -> "•".repeat(item.digits.coerceIn(5, 8))
            }
            TokenUi(
                item = item,
                plainSecret = secret,
                code = result.code,
                displayCode = if (hide) masked else result.code,
                remaining = result.remaining,
                progress = result.progress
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

    /** 设置页切换隐藏验证码后调用，立即刷新列表显示。 */
    fun setHideCodes(hide: Boolean) {
        _uiState.update {
            val items = it.tokens.map { t -> t.item }
            it.copy(hideCodes = hide, tokens = buildTokens(items))
        }
    }

    fun findPasskey(id: Long): PasskeyItem? =
        _uiState.value.passkeys.firstOrNull { it.id == id }

    fun setQuery(q: String) = _uiState.update { it.copy(query = q) }

    fun addToken(
        issuer: String,
        account: String,
        secret: String,
        period: Int,
        digits: Int,
        algorithm: String,
        tags: String = "",
        type: String = TotpItem.TYPE_TOTP,
        counter: Long = 0L
    ) {
        viewModelScope.launch {
            repo?.add(issuer, account, secret, period, digits, algorithm, tags, type, counter)
        }
    }

    fun addPasskey(rpId: String, rpName: String, account: String, credentialId: String) {
        viewModelScope.launch {
            passkeyRepo?.add(rpId, rpName, account, credentialId, source = PasskeyItem.SOURCE_SYSTEM)
        }
    }

    fun addScannedPasskey(rpName: String, rpId: String, account: String, tags: String, rawPayload: String) {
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

    fun addSshKey(
        label: String,
        publicKey: String,
        application: String,
        pinPolicy: String,
        touchPolicy: String,
        deviceId: String,
        tags: String,
        note: String
    ) {
        viewModelScope.launch {
            sshRepo?.add(label, publicKey, application, pinPolicy, touchPolicy, deviceId, tags, note)
        }
    }

    fun addHwKey(
        model: String,
        serial: String,
        boundSite: String,
        location: String,
        recoveryCodes: String,
        rotateAt: Long,
        note: String,
        tags: String
    ) {
        viewModelScope.launch {
            hwRepo?.add(model, serial, boundSite, location, recoveryCodes, rotateAt, note, tags)
        }
    }

    fun updateToken(item: TotpItem) {
        viewModelScope.launch { repo?.update(item) }
    }

    fun setEnabled(item: TotpItem, enabled: Boolean) {
        viewModelScope.launch { repo?.setEnabled(item, enabled) }
    }

    fun stepHotpCounter(item: TotpItem) {
        viewModelScope.launch { repo?.incrementCounter(item) }
    }

    fun markHwKeyLost(item: HwKeyItem, lost: Boolean) {
        viewModelScope.launch { hwRepo?.update(item.copy(lost = lost)) }
    }

    fun deleteToken(item: TotpItem) {
        viewModelScope.launch { repo?.delete(item) }
    }

    fun deletePasskey(item: PasskeyItem) {
        viewModelScope.launch { passkeyRepo?.delete(item) }
    }

    fun deleteSshKey(item: SshFidoItem) {
        viewModelScope.launch { sshRepo?.delete(item) }
    }

    fun deleteHwKey(item: HwKeyItem) {
        viewModelScope.launch { hwRepo?.delete(item) }
    }

    fun markUsed(item: TotpItem) {
        viewModelScope.launch { repo?.markUsed(item) }
    }
}