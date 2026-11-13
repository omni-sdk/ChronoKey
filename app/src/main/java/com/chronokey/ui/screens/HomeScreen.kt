package com.chronokey.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronokey.data.local.PasskeyItem
import com.chronokey.data.local.TotpItem
import com.chronokey.security.Settings
import com.chronokey.ui.HomeViewModel
import com.chronokey.ui.TokenUi
import com.chronokey.ui.components.OtpCard
import com.chronokey.ui.components.PasskeyCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onSettings: () -> Unit,
    onPasskeyClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<TokenUi?>(null) }
    var pendingDelete by remember { mutableStateOf<TotpItem?>(null) }
    var editing by remember { mutableStateOf<TotpItem?>(null) }
    var passkeyLongPress by remember { mutableStateOf<PasskeyItem?>(null) }
    var passkeyDelete by remember { mutableStateOf<PasskeyItem?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("验证器") },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.Add, contentDescription = "添加")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("扫码添加") }, onClick = { menuExpanded = false; onScan() })
                    DropdownMenuItem(text = { Text("手动输入") }, onClick = { menuExpanded = false; onManual() })
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            state.fatalError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                label = { Text("搜索发行方 / 账号 / 标签") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.isEmpty -> Text(
                        text = if (state.query.isBlank()) "还没有凭据，点击 + 添加" else "无匹配结果",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        items(state.filteredPasskeys, key = { "pk-${it.id}" }) { pk ->
                            PasskeyCard(
                                rpName = pk.rpName,
                                rpId = pk.rpId,
                                account = pk.account,
                                createdAt = pk.createdAt,
                                lastUsedAt = pk.lastUsedAt,
                                tags = pk.tags,
                                onClick = { onPasskeyClick(pk.id) },
                                onLongClick = { passkeyLongPress = pk }
                            )
                        }
                        items(state.filtered, key = { "totp-${it.item.id}" }) { token ->
                            OtpCard(
                                issuer = token.item.issuer,
                                account = token.item.account,
                                code = token.code,
                                remaining = token.remaining,
                                progress = token.progress,
                                enabled = token.item.enabled,
                                tags = token.item.tags,
                                onClick = {
                                    if (!token.item.enabled) {
                                        Toast.makeText(context, "该条目已禁用", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val clear = Settings.isClipClearEnabled(context)
                                        val secs = Settings.clipClearSeconds(context)
                                        copyToClipboard(context, token.code, if (clear) secs else 0)
                                        viewModel.markUsed(token.item)
                                        Toast.makeText(context, "验证码已复制", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onLongClick = { actionTarget = token }
                            )
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { token ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text(token.item.issuer) },
            text = { Text(token.item.account) },
            confirmButton = { TextButton(onClick = { actionTarget = null }) { Text("关闭") } },
            dismissButton = {
                Column {
                    TextButton(onClick = {
                        val clear = Settings.isClipClearEnabled(context)
                        val secs = Settings.clipClearSeconds(context)
                        copyToClipboard(context, token.code, if (clear) secs else 0)
                        viewModel.markUsed(token.item)
                        actionTarget = null
                    }) { Text("复制") }
                    TextButton(onClick = { editing = token.item; actionTarget = null }) { Text("编辑") }
                    TextButton(onClick = {
                        viewModel.setEnabled(token.item, !token.item.enabled)
                        actionTarget = null
                    }) { Text(if (token.item.enabled) "禁用" else "启用") }
                    TextButton(onClick = { pendingDelete = token.item; actionTarget = null }) { Text("删除") }
                }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除令牌") },
            text = { Text("确定删除 ${item.issuer} / ${item.account} 吗？") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteToken(item); pendingDelete = null }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } }
        )
    }

    editing?.let { item ->
        EditTokenDialog(
            item = item,
            onDismiss = { editing = null },
            onSave = { updated -> viewModel.updateToken(updated); editing = null }
        )
    }

    passkeyLongPress?.let { pk ->
        AlertDialog(
            onDismissRequest = { passkeyLongPress = null },
            title = { Text(pk.rpName.ifBlank { pk.rpId }) },
            text = { Text("账号：${pk.account}") },
            confirmButton = { TextButton(onClick = { passkeyLongPress = null }) { Text("关闭") } },
            dismissButton = {
                Column {
                    TextButton(onClick = {
                        onPasskeyClick(pk.id)
                        passkeyLongPress = null
                    }) { Text("查看详情") }
                    TextButton(onClick = { passkeyDelete = pk; passkeyLongPress = null }) { Text("删除") }
                }
            }
        )
    }

    passkeyDelete?.let { pk ->
        AlertDialog(
            onDismissRequest = { passkeyDelete = null },
            title = { Text("删除登记") },
            text = { Text("将移除本应用中的元信息与保存的原始二维码内容。系统凭据库中的私钥请在系统设置中管理。") },
            confirmButton = {
                TextButton(onClick = { viewModel.deletePasskey(pk); passkeyDelete = null }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { passkeyDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun EditTokenDialog(
    item: TotpItem,
    onDismiss: () -> Unit,
    onSave: (TotpItem) -> Unit
) {
    var issuer by remember { mutableStateOf(item.issuer) }
    var account by remember { mutableStateOf(item.account) }
    var tags by remember { mutableStateOf(item.tags) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑条目") },
        text = {
            Column {
                OutlinedTextField(value = issuer, onValueChange = { issuer = it }, label = { Text("发行方") }, singleLine = true)
                OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text("账号") }, singleLine = true)
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("标签") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(item.copy(issuer = issuer.ifBlank { item.issuer }, account = account.ifBlank { item.account }, tags = tags))
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private fun copyToClipboard(context: Context, text: String, autoClearSeconds: Int) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("otp", text))
    if (autoClearSeconds <= 0) return
    Handler(Looper.getMainLooper()).postDelayed({
        runCatching {
            val cur = cm.primaryClip?.getItemAt(0)?.text
            if (cur == text) cm.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }, autoClearSeconds * 1000L)
}