package com.chronokey.domain

import android.net.Uri

/**
 * 二维码内容分流与 otpauth 解析。
 *
 * - otpauth://totp/...  → TOTP 添加
 * - webauthn:// 或包含 publicKey 的 JSON → 通行密钥请求
 * - 其他 → 纯文本
 */
object OtpUriParser {

    data class Parsed(
        val issuer: String,
        val account: String,
        val secret: String,
        val period: Int,
        val digits: Int,
        val algorithm: String
    )

    enum class QrKind { TOTP, PASSKEY, TEXT }

    /** 仅判断类型，不解析细节。 */
    fun classify(raw: String): QrKind {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("otpauth://", ignoreCase = true) -> QrKind.TOTP
            trimmed.startsWith("webauthn://", ignoreCase = true) -> QrKind.PASSKEY
            trimmed.startsWith("fido://", ignoreCase = true) -> QrKind.PASSKEY
            trimmed.startsWith("{") && trimmed.contains("publicKey", ignoreCase = true) -> QrKind.PASSKEY
            else -> QrKind.TEXT
        }
    }

    /**
     * 解析 otpauth 链接。仅支持 totp，secret 必须为合法 Base32。
     */
    fun parse(raw: String): Parsed? {
        return try {
            val uri = Uri.parse(raw)
            if (!uri.scheme.equals("otpauth", ignoreCase = true)) return null
            if (!uri.host.equals("totp", ignoreCase = true)) return null

            val path = uri.path?.trimStart('/') ?: ""
            val decodedPath = Uri.decode(path)
            var issuer = ""
            var account = decodedPath
            if (decodedPath.contains(":")) {
                val idx = decodedPath.indexOf(':')
                issuer = decodedPath.substring(0, idx).trim()
                account = decodedPath.substring(idx + 1).trim()
            }
            if (issuer.isEmpty()) {
                issuer = uri.getQueryParameter("issuer")?.trim().orEmpty()
            }
            val secret = uri.getQueryParameter("secret") ?: return null
            if (!TotpEngine.isValidBase32(secret)) return null

            val period = uri.getQueryParameter("period")?.toIntOrNull() ?: 30
            val digits = uri.getQueryParameter("digits")?.toIntOrNull() ?: 6
            val algorithm = (uri.getQueryParameter("algorithm") ?: "SHA1").uppercase()

            Parsed(
                issuer = issuer.ifEmpty { "未命名" },
                account = account.ifEmpty { "未知账号" },
                secret = secret.uppercase(),
                period = period,
                digits = digits,
                algorithm = algorithm
            )
        } catch (e: Exception) {
            null
        }
    }
}