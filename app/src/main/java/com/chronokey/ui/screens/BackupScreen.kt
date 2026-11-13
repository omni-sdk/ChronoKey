package com.chronokey.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.chronokey.data.HwKeyRepository
import com.chronokey.data.PasskeyRepository
import com.chronokey.data.SshFidoRepository
import com.chronokey.data.TotpRepository
import com.chronokey.data.backup.BackupManager
import com.chronokey.data.local.AppDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

/**
 * 备份与恢复页。
 *
 * - 导出：选择保存位置 + 设置密码，写出加密备份包（TOTP/Passkey/SSH-FIDO/硬件台账）
 * - 导入：选择文件 + 输入密码；冲突逐项弹窗
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { runCatching { AppDatabase.get(context) }.getOrNull() }
    val manager = remember {
        db?.let {
            BackupManager(
                context = context,
                totpRepo = TotpRepository(it.totpDao()),
                passkeyRepo = PasskeyRepository(it.passkeyDao()),
                sshRepo = SshFidoRepository(it.sshFidoDao()),
                hwRepo = HwKeyRepository(it.hwKeyDao())
            )
        }
    }

    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var currentConflict by remember { mutableStateOf<Pair<String, String>?>(null) }
    var conflictDeferred by remember { mutableStateOf<CompletableDeferred<BackupManager.ConflictChoice>?>(null) }

    fun resolveConflict(choice: BackupManager.ConflictChoice) {
        conflictDeferred?.complete(choice)
        conflictDeferred = null
        currentConflict = null
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val m = manager ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        if (password.length < 6) { status = "密码至少 6 位"; return@rememberLauncherForActivityResult }
        busy = true
        scope.launch {
            m.export(uri, password.toCharArray())
                .onSuccess { status = "已导出 $it 条记录" }
                .onFailure { status = "导出失败：${it.message}" }
            busy = false
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val m = manager ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        if (password.length < 6) { status = "密码至少 6 位"; return@rememberLauncherForActivityResult }
        busy = true
        scope.launch {
            val resolver = BackupManager.ConflictResolver { issuer, account ->
                val deferred = CompletableDeferred<BackupManager.ConflictChoice>()
                conflictDeferred = deferred
                currentConflict = issuer to account
                deferred.await()
            }
            m.import(uri, password.toCharArray(), resolver)
                .onSuccess {
                    status = "导入完成：OTP 新增 ${it.added}，跳过 ${it.skipped}，替换 ${it.replaced}，副本 ${it.duplicated}；" +
                        "Passkey ${it.passkeyAdded}；SSH ${it.sshAdded}；硬件 ${it.hwAdded}"
                }
                .onFailure { status = "导入失败：${it.message}" }
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("备份与恢复") },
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
            Text(
                "备份包使用密码加密，包含 TOTP 密文、Passkey 元信息、SSH-FIDO 公钥与硬件密钥台账，不含任何私钥。",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("备份密码（至少 6 位）") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { exportLauncher.launch("chronokey-backup.ckb") },
                enabled = manager != null && !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("导出加密备份") }
            Button(
                onClick = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                enabled = manager != null && !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("导入备份") }
            Text(
                "导入采用合并策略：新条目新增；OTP 同名条目逐项询问保留旧 / 使用新 / 两者都保留，不删除原有数据。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }

    currentConflict?.let { (issuer, account) ->
        AlertDialog(
            onDismissRequest = { resolveConflict(BackupManager.ConflictChoice.KEEP_OLD) },
            title = { Text("导入冲突") },
            text = { Text("$issuer / $account 已存在，请选择处理方式。") },
            confirmButton = {
                TextButton(onClick = { resolveConflict(BackupManager.ConflictChoice.KEEP_OLD) }) { Text("保留旧") }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = { resolveConflict(BackupManager.ConflictChoice.USE_NEW) }) { Text("使用新") }
                    TextButton(onClick = { resolveConflict(BackupManager.ConflictChoice.KEEP_BOTH) }) { Text("两者都保留") }
                }
            }
        )
    }
}