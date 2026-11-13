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
import androidx.compose.foundation.layout.fillMaxWidth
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
 * - webauthn / fido → 通行密钥请求提示（自研 caBLE 扫码注册暂缓，走系统 CredentialManager）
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
    var passkeyNotice by remember { mutableStateOf<String?>(null) }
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
                            OtpUriParser.QrKind.PASSKEY -> {
                                passkeyNotice = if (PasskeySupport.isAvailable()) {
                                    "已识别通行密钥请求。跨设备 caBLE 扫码注册由系统凭据服务接管，本版本暂未自研该传输层。请在支持通行密钥的网站或系统设置中发起注册。"
                                } else {
                                    PasskeySupport.unavailableReason() ?: "当前系统不支持通行密钥"
                                }
                            }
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

    passkeyNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { passkeyNotice = null; releaseLock() },
            title = { Text("通行密钥") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { passkeyNotice = null; releaseLock() }) { Text("知道了") }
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

/**
 * 相机预览与二维码分析。
 * @param locked 为 true 时暂停回调，避免同一码重复触发；由外层在弹窗关闭后置回 false。
 */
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
                processImageProxy(scanner, imageProxy, onQrResult)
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
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp)
        ) {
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