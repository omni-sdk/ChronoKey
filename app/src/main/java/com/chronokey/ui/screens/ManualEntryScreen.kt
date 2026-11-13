package com.chronokey.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chronokey.data.local.TotpItem
import com.chronokey.domain.TotpEngine
import com.chronokey.ui.HomeViewModel

/**
 * OTP 手动录入页，支持 TOTP / HOTP / Steam 三种类型。
 *
 * - TOTP：周期默认 30，位数默认 6
 * - HOTP：初始计数器，默认 0
 * - Steam：位数固定 5，字符集由引擎决定
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntryScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit
) {
    var issuer by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("30") }
    var digits by remember { mutableStateOf("6") }
    var algorithm by remember { mutableStateOf("SHA1") }
    var type by remember { mutableStateOf(TotpItem.TYPE_TOTP) }
    var counter by remember { mutableStateOf("0") }
    var tags by remember { mutableStateOf("") }
    var algorithmExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }
    var secretError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("手动录入") },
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
            ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                OutlinedTextField(
                    value = type,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("类型") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                    listOf(
                        TotpItem.TYPE_TOTP to "TOTP 时间型",
                        TotpItem.TYPE_HOTP to "HOTP 计数器型",
                        TotpItem.TYPE_STEAM to "Steam Guard"
                    ).forEach { (value, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            type = value
                            if (value == TotpItem.TYPE_STEAM) digits = "5"
                            typeExpanded = false
                        })
                    }
                }
            }

            OutlinedTextField(
                value = issuer,
                onValueChange = { issuer = it },
                label = { Text("发行方") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = account,
                onValueChange = { account = it },
                label = { Text("账号") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it; secretError = null },
                label = { Text("密钥 (Base32)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = secretError != null,
                supportingText = { secretError?.let { Text(it) } }
            )

            if (type == TotpItem.TYPE_HOTP) {
                OutlinedTextField(
                    value = counter,
                    onValueChange = { counter = it.filter { c -> c.isDigit() } },
                    label = { Text("初始计数器") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            if (type != TotpItem.TYPE_STEAM) {
                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it.filter { c -> c.isDigit() } },
                    label = { Text("周期（秒）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = digits,
                    onValueChange = { digits = it.filter { c -> c.isDigit() } },
                    label = { Text("位数") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                ExposedDropdownMenuBox(
                    expanded = algorithmExpanded,
                    onExpandedChange = { algorithmExpanded = it }
                ) {
                    OutlinedTextField(
                        value = algorithm,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("算法") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = algorithmExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = algorithmExpanded,
                        onDismissRequest = { algorithmExpanded = false }
                    ) {
                        listOf("SHA1", "SHA256", "SHA512").forEach { alg ->
                            DropdownMenuItem(text = { Text(alg) }, onClick = {
                                algorithm = alg
                                algorithmExpanded = false
                            })
                        }
                    }
                }
            } else {
                Text(
                    "Steam Guard 使用 SHA1、30 秒周期、5 位字符码，无需配置算法与位数。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("标签（可选）") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!TotpEngine.isValidBase32(secret)) {
                        secretError = "密钥不是合法的 Base32"
                        return@Button
                    }
                    val p = period.toIntOrNull() ?: 30
                    val d = digits.toIntOrNull() ?: if (type == TotpItem.TYPE_STEAM) 5 else 6
                    val c = counter.toLongOrNull() ?: 0L
                    viewModel.addToken(
                        issuer = issuer.ifBlank { "未命名" },
                        account = account.ifBlank { "未知账号" },
                        secret = secret.uppercase(),
                        period = if (p in 10..120) p else 30,
                        digits = if (d in 5..8) d else 6,
                        algorithm = algorithm,
                        tags = tags,
                        type = type,
                        counter = c
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存")
            }
        }
    }
}