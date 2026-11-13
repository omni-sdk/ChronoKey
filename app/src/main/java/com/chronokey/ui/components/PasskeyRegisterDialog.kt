package com.chronokey.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 通行密钥扫码登记表单。
 *
 * 定位说明：本应用不参与系统 FIDO 认证流程，此表单只登记展示用元信息。
 * credentialId 由扫码内容派生占位值，并非系统真实凭据 ID，UI 上会标注。
 */
@Composable
fun PasskeyRegisterDialog(
    placeholderId: String,
    onDismiss: () -> Unit,
    onSave: (rpName: String, rpId: String, account: String, tags: String) -> Unit
) {
    var rpName by remember { mutableStateOf("") }
    var rpId by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("登记通行密钥") },
        text = {
            Column {
                Text(
                    "仅登记元信息用于台账管理。真正的私钥由系统凭据服务托管，本应用无法读取或导出。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rpName,
                    onValueChange = { rpName = it },
                    label = { Text("站点名称，如 GitHub") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = rpId,
                    onValueChange = { rpId = it },
                    label = { Text("域名，如 github.com（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text("账号") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("标签（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = rpName.isNotBlank() && account.isNotBlank(),
                onClick = {
                    onSave(rpName.trim(), rpId.trim().ifBlank { rpName.trim() }, account.trim(), tags.trim())
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}