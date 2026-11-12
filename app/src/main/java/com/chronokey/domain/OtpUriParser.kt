package com.chronokey.domain

import android.net.Uri

/**
 * 解析 otpauth://totp/issuer:account?secret=...&period=30&digits=6&algorithm=SHA1
 * 不支持 hotp。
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