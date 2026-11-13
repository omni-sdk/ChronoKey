package com.chronokey.util

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地日志：仅保存操作事件，不记录任何密钥、验证码、账号明文。
 *
 * - 文件位置：filesDir/logs/chronokey.log
 * - 单文件上限 256KB，超出后截断保留后半
 * - 不上传网络
 */
object LocalLogger {

    private const val TAG = "LocalLogger"
    private const val MAX_BYTES = 256 * 1024
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    private fun file(context: Context): File =
        File(context.filesDir, "logs").apply { if (!exists()) mkdirs() }
            .let { File(it, "chronokey.log") }

    @Synchronized
    fun log(context: Context, event: String, detail: String = "") {
        try {
            val f = file(context)
            if (f.exists() && f.length() > MAX_BYTES) {
                val tail = f.readBytes().takeLast(MAX_BYTES / 2).toByteArray()
                f.writeBytes(tail)
            }
            f.appendText("${fmt.format(Date())} | $event | $detail\n")
        } catch (e: Exception) {
            Log.e(TAG, "write log failed", e)
        }
    }

    fun readAll(context: Context): String = runCatching { file(context).readText() }
        .getOrDefault("")

    fun clear(context: Context) {
        runCatching { file(context).writeText("") }
    }
}