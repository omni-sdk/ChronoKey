package com.chronokey.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.chronokey.data.local.PasskeyItem
import com.chronokey.ui.components.QrCodeView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 通行密钥 / 扫码凭据详情页。
 *
 * 展示内容：
 * - 元信息：站点、账号、标签、来源、创建与最后使用时间
 * - 原始二维码图：可完整查看、放大滚动
 * - 原始文本：可滚动查看、一键复制
 *
 * 安全说明：这里展示的是扫码得到的原始请求内容，不含私钥。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasskeyDetailScreen(
    item: PasskeyItem,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    val hasPayload = item.rawPayload.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.rpName.ifBlank { item.rpId }) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("账号：${item.account}", style = MaterialTheme.typography.bodyLarge)
            if (item.rpId.isNotBlank()) {
                Text("站点：${item.rpId}", style = MaterialTheme.typography.bodyMedium)
            }
            Text("标签：${item.tags.ifBlank { "无" }}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "来源：${if (item.source == PasskeyItem.SOURCE_SCAN_LOG) "扫码登记" else "系统凭据"}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text("创建：${fmt.format(Date(item.createdAt))}", style = MaterialTheme.typography.bodySmall)
            Text(
                "最后使用：${if (item.lastUsedAt > 0) fmt.format(Date(item.lastUsedAt)) else "未使用"}",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            if (hasPayload) {
                Text("二维码原始内容", style = MaterialTheme.typography.titleMedium)
                Text(
                    "这是扫码时识别到的完整内容，可重新展示为二维码或复制原文。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QrCodeView(content = item.rawPayload, sizeDp = 240)
                Text(
                    text = item.rawPayload,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            copy(context, item.rawPayload)
                            Toast.makeText(context, "原始内容已复制", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("复制原文") }
                }
            } else {
                Text(
                    "该条目未保存二维码原文（系统凭据注册时无原始码）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()
            Text(
                "私钥由系统凭据服务托管，本应用无法读取或导出。删除此条目仅移除本应用中的登记信息。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text("删除登记信息")
            }
        }
    }
}

private fun copy(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("payload", text))
}