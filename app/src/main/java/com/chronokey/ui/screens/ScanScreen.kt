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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashOff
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
import com.chronokey.ui.HomeViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private const val TAG = "ScanScreen"

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit
) {
    val permission = rememberPermissionState(Manifest.permission.CAMERA)
    var parsed by remember { mutableStateOf<OtpUriParser.Parsed?>(null) }
    var invalidQr by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.status.isGranted) permission.launchPermissionRequest()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("扫码添加") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (permission.status.isGranted) {
                CameraPreview(
                    onQrResult = { raw ->
                        val p = OtpUriParser.parse(raw)
                        if (p != null) parsed = p else invalidQr = true
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("需要相机权限")
                    Text("扫码添加令牌需要相机权限，请授权后重试。")
                    Button(onClick = { permission.launchPermissionRequest() }) {
                        Text("申请权限")
                    }
                }
            }
        }
    }

    parsed?.let { p ->
        AlertDialog(
            onDismissRequest = { parsed = null },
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
                TextButton(onClick = { parsed = null }) { Text("取消") }
            }
        )
    }

    if (invalidQr) {
        AlertDialog(
            onDismissRequest = { invalidQr = false },
            title = { Text("提示") },
            text = { Text("不是有效的 TOTP 二维码") },
            confirmButton = {
                TextButton(onClick = { invalidQr = false }) { Text("知道了") }
            }
        )
    }
}

@Composable
private fun CameraPreview(onQrResult: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    var flashOn by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    var hasResult by remember { mutableStateOf(false) }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor) { imageProxy ->
                if (hasResult) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                processImageProxy(scanner, imageProxy) { raw ->
                    if (!hasResult) {
                        hasResult = true
                        onQrResult(raw)
                    }
                }
            }
            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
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
                .fillMaxWidth(0.7f)
                .background(Color.Transparent)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp)
        ) {
            IconButton(onClick = {
                flashOn = !flashOn
                camera?.cameraControl?.enableTorch(flashOn)
            }) {
                Icon(
                    imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "闪光灯",
                    tint = MaterialTheme.colorScheme.onPrimary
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