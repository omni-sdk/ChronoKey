package com.chronokey.domain

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * TOTP 生成引擎（RFC 6238）。
 */
object TotpEngine {

    private val BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray()

    fun generate(
        secretBase32: String,
        timestampSeconds: Long = System.currentTimeMillis() / 1000,
        period: Int = 30,
        digits: Int = 6,
        algorithm: String = "SHA1"
    ): String {
        val counter = timestampSeconds / period
        val key = base32Decode(normalize(secretBase32))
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

    fun remainingSeconds(period: Int = 30, timestampSeconds: Long = System.currentTimeMillis() / 1000): Int {
        val rem = period - (timestampSeconds % period).toInt()
        return if (rem <= 0) period else rem
    }

    fun progress(period: Int = 30, timestampSeconds: Long = System.currentTimeMillis() / 1000): Float {
        val elapsed = (timestampSeconds % period).toFloat()
        return 1f - elapsed / period
    }

    private fun pow10(n: Int): Int {
        var r = 1
        repeat(n) { r *= 10 }
        return r
    }

    private fun normalize(s: String): String =
        s.uppercase().filter { it in BASE32_CHARS }

    fun isValidBase32(secret: String): Boolean {
        val clean = normalize(secret)
        if (clean.isEmpty()) return false
        return try {
            base32Decode(clean)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun base32Decode(encoded: String): ByteArray {
        val cleaned = encoded.uppercase().replace("=", "").filter { it in BASE32_CHARS }
        if (cleaned.isEmpty()) return ByteArray(0)
        var buffer = 0L
        var bits = 0
        val out = mutableListOf<Byte>()
        for (ch in cleaned) {
            val v = BASE32_CHARS.indexOf(ch)
            if (v < 0) throw IllegalArgumentException("非法 Base32 字符: $ch")
            buffer = (buffer shl 5) or v.toLong()
            bits += 5
            while (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}