package com.chronokey.domain

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Steam Guard OTP 引擎。
 *
 * 算法与 TOTP 相同（SHA1 / 30 秒 / 动态截断），但输出不是十进制数字，
 * 而是 5 位 Steam 字符集，用截断后的整数反复取模映射。
 */
object SteamOtpEngine {

    private const val ALPHABET = "23456789BCDFGHJKMNPQRTVWXY"
    private const val CODE_LENGTH = 5

    fun generate(
        secretBase32: String,
        timestampSeconds: Long = System.currentTimeMillis() / 1000,
        period: Int = 30
    ): String {
        val counter = timestampSeconds / period
        val key = TotpEngine.base32Decode(secretBase32)
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val counterBytes = ByteArray(8)
        var c = counter
        for (i in 7 downTo 0) {
            counterBytes[i] = (c and 0xFF).toByte()
            c = c shr 8
        }
        val hash = mac.doFinal(counterBytes)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        var binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)

        val sb = StringBuilder(CODE_LENGTH)
        repeat(CODE_LENGTH) {
            sb.append(ALPHABET[binary % ALPHABET.length])
            binary /= ALPHABET.length
        }
        return sb.toString()
    }
}