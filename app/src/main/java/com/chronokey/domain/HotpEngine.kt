package com.chronokey.domain

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HOTP 生成引擎（RFC 4226）。
 *
 * 与 TOTP 共用 HMAC + 动态截断，区别是计数器由调用方显式传入并持久化，
 * 每成功使用一次计数器 +1，防止重复消耗同一个码。
 */
object HotpEngine {

    fun generate(
        secretBase32: String,
        counter: Long,
        digits: Int = 6,
        algorithm: String = "SHA1"
    ): String {
        require(counter >= 0) { "计数器不能为负" }
        val key = TotpEngine.base32Decode(secretBase32)
        val macName = when (algorithm.uppercase()) {
            "SHA256", "HMACSHA256" -> "HmacSHA256"
            "SHA512", "HMACSHA512" -> "HmacSHA512"
            else -> "HmacSHA1"
        }
        val mac = Mac.getInstance(macName)
        mac.init(SecretKeySpec(key, macName))
        val counterBytes = ByteArray(8)
        var c = counter
        for (i in 7 downTo 0) {
            counterBytes[i] = (c and 0xFF).toByte()
            c = c shr 8
        }
        val hash = mac.doFinal(counterBytes)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % pow10(digits)
        return otp.toString().padStart(digits, '0')
    }

    private fun pow10(n: Int): Int {
        var r = 1
        repeat(n) { r *= 10 }
        return r
    }
}