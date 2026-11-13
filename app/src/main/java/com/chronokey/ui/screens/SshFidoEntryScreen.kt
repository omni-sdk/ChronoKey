package com.chronokey.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chronokey.data.local.SshFidoItem
import com.chronokey.ui.HomeViewModel

/**
 * SSH-FIDO 凭据录入页。
 *
 * 仅存档公钥与策略元信息，不生成私钥。公钥格式为 OpenSSH sk 公钥文本。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SshFidoEntryScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit
) {
    var label by remember { mutableStateOf("") }
    var publicKey by remember { mutableStateOf("") }
    var application by remember { mutableStateOf("ssh:") }
    var pinPolicy by remember { mutableStateOf("once") }
    var touchPolicy by remember { mutableStateOf("always") }
    var deviceId by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var pinExpanded by remember { mutableStateOf(false) }
    var touchExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("添加 SSH-FIDO 凭据") },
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
            Text(
                "仅存档公钥，不生成私钥。公钥需为 OpenSSH sk 格式，如 sk-ssh-ed25519@openssh.com AAAA...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("标签，如 GitHub SSH") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = publicKey,
                onValueChange = { publicKey = it; error = null },
                label = { Text("公钥文本") },
                minLines = 3,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = application,
                onValueChange = { application = it },
                label = { Text("应用标识") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(expanded = pinExpanded, onExpandedChange = { pinExpanded = it }) {
                OutlinedTextField(
                    value = pinPolicy,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("PIN 策略") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pinExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = pinExpanded, onDismissRequest = { pinExpanded = false }) {
                    SshFidoItem.PIN_POLICIES.forEach { p ->
                        DropdownMenuItem(text = { Text(p) }, onClick = { pinPolicy = p; pinExpanded = false })
                    }
                }
            }
            ExposedDropdownMenuBox(expanded = touchExpanded, onExpandedChange = { touchExpanded = it }) {
                OutlinedTextField(
                    value = touchPolicy,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("触摸策略") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = touchExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = touchExpanded, onDismissRequest = { touchExpanded = false }) {
                    SshFidoItem.TOUCH_POLICIES.forEach { p ->
                        DropdownMenuItem(text = { Text(p) }, onClick = { touchPolicy = p; touchExpanded = false })
                    }
                }
            }
            OutlinedTextField(
                value = deviceId,
                onValueChange = { deviceId = it },
                label = { Text("设备标识（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("标签（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（可选）") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (label.isBlank()) { error = "请填写标签"; return@Button }
                    if (!publicKey.trim().startsWith("sk-")) {
                        error = "公钥需以 sk- 开头"
                        return@Button
                    }
                    viewModel.addSshKey(
                        label.trim(), publicKey.trim(), application.trim(),
                        pinPolicy, touchPolicy, deviceId.trim(), tags.trim(), note.trim()
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存") }
        }
    }
}