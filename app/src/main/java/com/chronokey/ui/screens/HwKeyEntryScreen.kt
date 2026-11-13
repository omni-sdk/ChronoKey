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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.chronokey.ui.HomeViewModel

/**
 * 硬件密钥台账录入页。
 *
 * 记录实体密钥的型号、序列号、绑定站点、存放位置、恢复码与轮换日期。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HwKeyEntryScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit
) {
    var model by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var boundSite by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var recoveryCodes by remember { mutableStateOf("") }
    var rotateDays by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("添加硬件密钥") },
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
                "仅做台账管理，不参与签名。恢复码属于敏感信息，请谨慎填写。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it; error = null },
                label = { Text("型号，如 YubiKey 5 NFC") },
                singleLine = true,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = serial,
                onValueChange = { serial = it },
                label = { Text("序列号") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = boundSite,
                onValueChange = { boundSite = it },
                label = { Text("绑定站点") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("存放位置") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = recoveryCodes,
                onValueChange = { recoveryCodes = it },
                label = { Text("恢复码（可选）") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = rotateDays,
                onValueChange = { rotateDays = it.filter { c -> c.isDigit() } },
                label = { Text("多少天后提醒轮换（可选）") },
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
                    if (model.isBlank()) { error = "请填写型号"; return@Button }
                    val rotateAt = rotateDays.toLongOrNull()
                        ?.let { System.currentTimeMillis() + it * 24L * 60 * 60 * 1000 }
                        ?: 0L
                    viewModel.addHwKey(
                        model.trim(), serial.trim(), boundSite.trim(), location.trim(),
                        recoveryCodes.trim(), rotateAt, note.trim(), tags.trim()
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存") }
        }
    }
}