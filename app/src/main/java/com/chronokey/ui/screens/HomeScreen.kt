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
import androidx.compose.material.icons.filled.Favorite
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
import com.chronokey.data.local.HwKeyItem
import com.chronokey.data.local.PasskeyItem
import com.chronokey.data.local.SshFidoItem
import com.chronokey.data.local.TotpItem
import com.chronokey.security.Settings
import com.chronokey.ui.HomeViewModel
import com.chronokey.ui.TokenUi
import com.chronokey.ui.components.HwKeyCard
import com.chronokey.ui.components.OtpCard
import com.chronokey.ui.components.PasskeyCard
import com.chronokey.ui.components.SshFidoCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onSettings: () -> Unit,
    onPasskeyClick: (Long) -> Unit,
    onSshEntry: () -> Unit,
    onHwEntry: () -> Unit,
    onHealth: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<TokenUi?>(null) }
    var pendingDelete by remember { mutableStateOf<TotpItem?>(null) }
    var editing by remember { mutableStateOf<TotpItem?>(null) }
    var passkeyLongPress by remember { mutableStateOf<PasskeyItem?>(null) }
    var passkeyDelete by remember { mutableStateOf<PasskeyItem?>(null) }
    var sshDetail by remember { mutableStateOf<SshFidoItem?>(null) }
    var hwDetail by remember { mutableStateOf<HwKeyItem?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("ChronoKey") },
                actions = {
                    IconButton(onClick = onHealth) {
                        Icon(Icons.Default.Favorite, contentDescription = "健康检查")
                    }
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
                    DropdownMenuItem(text = { Text("手动录入 OTP") }, onClick = { menuExpanded = false; onManual() })
                    DropdownMenuItem(text = { Text("录入 SSH-FIDO") }, onClick = { menuExpanded = false; onSshEntry() })
                    DropdownMenuItem(text = { Text("录入硬件密钥") }, onClick = { menuExpanded = false; onHwEntry() })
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
                label = { Text("搜索名称 / 账号 / 标签") },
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
                        items(state.filtered, key = { "totp-${it.item.id}" }) { token ->
                            OtpCard(
                                issuer = token.item.issuer,
                                account = token.item.account,
                                code = token.code,
                                displayCode = token.displayCode,
                                remaining = token.remaining,
                                progress = token.progress,
                                enabled = token.item.enabled,
                                hideCodes = state.hideCodes,
                                tags = token.item.tags,
                                type = token.item.type,
                                counter = token.item.counter,
                                onStepCounter = { viewModel.stepHotpCounter(token.item) },
                                onClick = {
                                    if (!token.item.enabled) {
                                        Toast.makeText(context, "该条目已禁用", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val clear = Settings.isClipClearEnabled(context)
                                        val secs = Settings.clipClearSeconds(context)
                                        copyToClipboard(context, token.code, if (clear) secs else 0)
                                        viewModel.markUsed(token.item)
                                        Toast.makeText(context, "已复制验证码", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onLongClick = { actionTarget = token }
                            )
                        }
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
                        items(state.filteredSsh, key = { "ssh-${it.id}" }) { ssh ->
                            SshFidoCard(
                                label = ssh.label,
                                publicKey = ssh.publicKey,
                                tags = ssh.tags,
                                onClick = { sshDetail = ssh },
                                onLongClick = { sshDetail = ssh }
                            )
                        }
                        items(state.filteredHw, key = { "hw-${it.id}" }) { hw ->
                            HwKeyCard(
                                model = hw.model,
                                serial = hw.serial,
                                boundSite = hw.boundSite,
                                lost = hw.lost,
                                tags = hw.tags,
                                onClick = { hwDetail = hw },
                                onLongClick = { hwDetail = hw }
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
            text = {
                Column {
                    Text(token.item.account)
                    Text(
                        "当前验证码：${if (state.hideCodes) token.displayCode else token.code}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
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
            title = { Text("删除凭据") },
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
                    TextButton(onClick = { onPasskeyClick(pk.id); passkeyLongPress = null }) { Text("查看详情") }
                    TextButton(onClick = { passkeyDelete = pk; passkeyLongPress = null }) { Text("删除") }
                }
            }
        )
    }

    passkeyDelete?.let { pk ->
        AlertDialog(
            onDismissRequest = { passkeyDelete = null },
            title = { Text("删除登记") },
            text = { Text("将移除本应用中的元信息与原始二维码内容，不影响系统凭据库。") },
            confirmButton = {
                TextButton(onClick = { viewModel.deletePasskey(pk); passkeyDelete = null }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { passkeyDelete = null }) { Text("取消") } }
        )
    }

    sshDetail?.let { ssh ->
        AlertDialog(
            onDismissRequest = { sshDetail = null },
            title = { Text(ssh.label) },
            text = {
                Column {
                    Text("公钥：", style = MaterialTheme.typography.labelMedium)
                    Text(ssh.publicKey, style = MaterialTheme.typography.bodySmall)
                    Text("应用：${ssh.application}")
                    Text("PIN：${ssh.pinPolicy}　触摸：${ssh.touchPolicy}")
                    if (ssh.note.isNotBlank()) Text("备注：${ssh.note}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    copyToClipboard(context, ssh.publicKey, 0)
                    Toast.makeText(context, "公钥已复制", Toast.LENGTH_SHORT).show()
                }) { Text("复制公钥") }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = { sshDetail = null }) { Text("关闭") }
                    TextButton(onClick = { viewModel.deleteSshKey(ssh); sshDetail = null }) { Text("删除") }
                }
            }
        )
    }

    hwDetail?.let { hw ->
        AlertDialog(
            onDismissRequest = { hwDetail = null },
            title = { Text(hw.model) },
            text = {
                Column {
                    if (hw.serial.isNotBlank()) Text("序列号：${hw.serial}")
                    if (hw.boundSite.isNotBlank()) Text("绑定站点：${hw.boundSite}")
                    if (hw.location.isNotBlank()) Text("存放位置：${hw.location}")
                    if (hw.recoveryCodes.isNotBlank()) Text("恢复码：${hw.recoveryCodes}")
                    if (hw.note.isNotBlank()) Text("备注：${hw.note}")
                    if (hw.lost) Text("状态：已标记丢失", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { TextButton(onClick = { hwDetail = null }) { Text("关闭") } },
            dismissButton = {
                Column {
                    TextButton(onClick = {
                        viewModel.markHwKeyLost(hw, !hw.lost)
                        hwDetail = null
                    }) { Text(if (hw.lost) "取消丢失标记" else "标记丢失") }
                    TextButton(onClick = { viewModel.deleteHwKey(hw); hwDetail = null }) { Text("删除") }
                }
            }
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