package com.chronokey.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronokey.passkey.PasskeySupport
import com.chronokey.security.Settings
import com.chronokey.ui.theme.ThemeMode
import com.chronokey.ui.theme.ThemeStore
import com.chronokey.util.LocalLogger

/**
 * 设置页：外观、验证码显示、通用、安全、通行密钥、备份、日志、关于。
 *
 * 主题切换即时生效：ThemeStore 用 StateFlow 承载，MainActivity 订阅后重组。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onHideCodesChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val themeMode by ThemeStore.mode.collectAsStateWithLifecycle()
    var appLock by remember { mutableStateOf(Settings.isAppLockEnabled(context)) }
    var clipClear by remember { mutableStateOf(Settings.isClipClearEnabled(context)) }
    var hideCodes by remember { mutableStateOf(Settings.isHideCodesEnabled(context)) }
    var clipSeconds by remember { mutableIntStateOf(Settings.clipClearSeconds(context)) }
    var showLog by remember { mutableStateOf(false) }
    var logText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("外观", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { ThemeStore.set(context, mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "跟随系统"
                                    ThemeMode.LIGHT -> "浅色"
                                    ThemeMode.DARK -> "深色"
                                }
                            )
                        }
                    )
                }
            }
            Text(
                "切换后立即生效",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text("验证码显示", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("隐藏验证码")
                    Text(
                        "开启后列表显示为掩码，防止旁人窥屏；点击卡片仍可复制真实码",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = hideCodes,
                    onCheckedChange = {
                        hideCodes = it
                        Settings.setHideCodesEnabled(context, it)
                        onHideCodesChanged(it)
                    }
                )
            }

            HorizontalDivider()
            Text("通用", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("剪贴板自动清理")
                    Text(
                        "复制验证码后 $clipSeconds 秒自动清空",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = clipClear,
                    onCheckedChange = { clipClear = it; Settings.setClipClearEnabled(context, it) }
                )
            }
            if (clipClear) {
                Slider(
                    value = clipSeconds.toFloat(),
                    onValueChange = { clipSeconds = it.toInt() },
                    onValueChangeFinished = { Settings.setClipClearSeconds(context, clipSeconds) },
                    valueRange = 10f..120f,
                    steps = 10
                )
            }

            HorizontalDivider()
            Text("安全", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("应用锁")
                    Text(
                        "打开或切回应用时需指纹/人脸/设备密码验证",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appLock,
                    onCheckedChange = { appLock = it; Settings.setAppLockEnabled(context, it) }
                )
            }

            HorizontalDivider()
            Text("通行密钥", style = MaterialTheme.typography.titleMedium)
            PasskeySupport.unavailableReason()?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } ?: Text(
                "已启用；本应用做台账登记，认证由系统凭据服务完成",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()
            Text("备份与迁移", style = MaterialTheme.typography.titleMedium)
            Text(
                "加密备份包含 OTP、Passkey 元信息、SSH-FIDO 公钥与硬件台账",
                style = MaterialTheme.typography.bodySmall
            )
            Button(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text("打开备份与恢复") }

            HorizontalDivider()
            Text("日志", style = MaterialTheme.typography.titleMedium)
            Button(onClick = {
                logText = LocalLogger.readAll(context).ifBlank { "暂无日志" }
                showLog = true
            }) { Text("查看本地日志") }
            TextButton(onClick = { LocalLogger.clear(context) }) { Text("清空日志") }

            HorizontalDivider()
            Text("关于", style = MaterialTheme.typography.titleMedium)
            Text("ChronoKey 1.3.1", style = MaterialTheme.typography.bodyMedium)
            Text(
                "OTP 全家桶 + 统一凭据台账，离线优先",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text("本地日志") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(logText, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showLog = false }) { Text("关闭") } }
        )
    }
}