package com.chronokey.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * 二维码渲染组件。
 *
 * 用于展示已保存的原始扫码内容，支持较长文本（FIDO 混合传输码约 170 字符）。
 * 编码失败时降级为提示文本，不崩溃。
 */
@Composable
fun QrCodeView(
    content: String,
    modifier: Modifier = Modifier,
    sizeDp: Int = 220
) {
    val bitmap = remember(content) { runCatching { encodeQr(content, 640) }.getOrNull() }
    Box(modifier = modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "二维码",
                modifier = Modifier.size(sizeDp.dp)
            )
        } else {
            Text(
                "无法渲染二维码",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * 生成二维码位图。
 * @param sizePx 输出边长（像素），内部按内容长度自动降级纠错等级
 */
private fun encodeQr(content: String, sizePx: Int): Bitmap {
    require(content.isNotEmpty()) { "内容为空" }
    val hints = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to if (content.length > 200) {
            ErrorCorrectionLevel.L
        } else {
            ErrorCorrectionLevel.M
        },
        EncodeHintType.MARGIN to 1
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val w = matrix.width
    val h = matrix.height
    val pixels = IntArray(w * h)
    for (y in 0 until h) {
        for (x in 0 until w) {
            pixels[y * w + x] = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
    }
    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, w, 0, 0, w, h)
    }
}