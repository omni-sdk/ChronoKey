package com.chronokey.ui.screens

import android.Manifest
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.chronokey.domain.OtpUriParser
import com.chronokey.passkey.PasskeySupport
import com.chronokey.ui.HomeViewModel
import com.chronokey.ui.components.PasskeyRegisterDialog
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private const val TAG = "ScanScreen"

/**
 * 扫码页。识别结果按类型分流：
 * - otpauth → TOTP 确认入库
 * - FIDO:/webauthn/fido → 通行密钥，提示并支持登记原始内容
 * - 其他 → 文本预览
 */
@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit
) {
    val permission = rememberPermissionState(Manifest.permission.CAMERA)
    var parsed by remember { mutableStateOf<OtpUriParser.Parsed?>(null) }
    var invalidQr by remember { mutableStateOf(false) }
    var textPreview by remember { mutableStateOf<String?>(null) }
    var passkeyPayload by remember { mutableStateOf<String?>(null) }
    var showRegister by remember { mutableStateOf(false) }
    var scanLocked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.status.isGranted) permission.launchPermissionRequest()
    }

    fun releaseLock() {
        scanLocked = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("扫码添加") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (permission.status.isGranted) {
                CameraPreview(
                    locked = scanLocked,
                    onQrResult = { raw ->
                        scanLocked = true
                        when (OtpUriParser.classify(raw)) {
                            OtpUriParser.QrKind.TOTP -> {
                                val p = OtpUriParser.parse(raw)
                                if (p != null) parsed = p else invalidQr = true
                            }
                            OtpUriParser.QrKind.PASSKEY -> passkeyPayload = raw
                            OtpUriParser.QrKind.TEXT -> textPreview = raw
                        }
                    }
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("需要相机权限")
                    Text("扫码添加令牌需要相机权限，请授权后重试。")
                    Button(onClick = { permission.launchPermissionRequest() }) { Text("申请权限") }
                }
            }
        }
    }

    parsed?.let { p ->
        AlertDialog(
            onDismissRequest = { parsed = null; releaseLock() },
            title = { Text("确认添加") },
            text = {
                Column {
                    Text("发行方：${p.issuer}")
                    Text("账号：${p.account}")
                    Text("周期：${p.period}s  位数：${p.digits}  算法：${p.algorithm}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addToken(p.issuer, p.account, p.secret, p.period, p.digits, p.algorithm)
                    parsed = null
                    onBack()
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { parsed = null; releaseLock() }) { Text("取消") }
            }
        )
    }

    if (invalidQr) {
        AlertDialog(
            onDismissRequest = { invalidQr = false; releaseLock() },
            title = { Text("提示") },
            text = { Text("不是有效的 TOTP 二维码") },
            confirmButton = {
                TextButton(onClick = { invalidQr = false; releaseLock() }) { Text("知道了") }
            }
        )
    }

    passkeyPayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { passkeyPayload = null; releaseLock() },
            title = { Text("已识别通行密钥二维码") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(buildPasskeyNotice(), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showRegister = true }) { Text("登记到台账") }
            },
            dismissButton = {
                TextButton(onClick = { passkeyPayload = null; releaseLock() }) { Text("关闭") }
            }
        )
    }

    if (showRegister) {
        PasskeyRegisterDialog(
            placeholderId = "scan",
            onDismiss = { showRegister = false; passkeyPayload = null; releaseLock() },
            onSave = { rpName, rpId, account, tags ->
                val raw = passkeyPayload.orEmpty()
                viewModel.addScannedPasskey(rpName, rpId, account, tags, raw)
                showRegister = false
                passkeyPayload = null
                releaseLock()
                onBack()
            }
        )
    }

    textPreview?.let { txt ->
        AlertDialog(
            onDismissRequest = { textPreview = null; releaseLock() },
            title = { Text("无法识别的内容") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(txt.take(500), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { textPreview = null; releaseLock() }) { Text("关闭") }
            }
        )
    }
}

private fun buildPasskeyNotice(): String {
    val base = "这是通行密钥（Passkey）跨设备注册码，不是 TOTP 验证码，无法生成动态口令。\n\n" +
        "它的用途是让手机作为认证器，与电脑浏览器配对完成注册。私钥由系统凭据服务生成并托管，本应用无法读取。\n\n" +
        "你可以把这次扫码登记到台账，方便日后查看是哪个站点、哪个账号配置了通行密钥，并可随时调出原始二维码内容。\n\n"
    val reason = PasskeySupport.unavailableReason()
    return if (reason != null) base + "系统通行密钥能力：$reason" else base + "系统通行密钥能力：可用"
}

@Composable
private fun CameraPreview(
    locked: Boolean,
    onQrResult: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    val lockedState = rememberUpdatedState(locked)
    val resultState = rememberUpdatedState(onQrResult)
    var flashOn by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

    LaunchedEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor) { imageProxy ->
                if (lockedState.value) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                processImageProxy(scanner, imageProxy) { raw -> resultState.value(raw) }
            }
            try {
                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Log.e(TAG, "相机初始化失败", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            scanner.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(260.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                .background(Color.Transparent)
        )
        Column(modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp)) {
            IconButton(onClick = {
                flashOn = !flashOn
                camera?.cameraControl?.enableTorch(flashOn)
            }) {
                Icon(
                    imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "闪光灯",
                    tint = Color.White
                )
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
private fun processImageProxy(
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    imageProxy: ImageProxy,
    onResult: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(image)
        .addOnSuccessListener { barcodes ->
            for (barcode in barcodes) {
                if (barcode.format == Barcode.FORMAT_QR_CODE) {
                    barcode.rawValue?.let { onResult(it) }
                    break
                }
            }
        }
        .addOnFailureListener { e -> Log.e(TAG, "条码识别失败", e) }
        .addOnCompleteListener { imageProxy.close() }
}