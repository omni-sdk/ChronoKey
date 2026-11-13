package com.chronokey.domain

import com.chronokey.data.local.TotpItem

/**
 * OTP 统一入口，按 type 分发到对应引擎。
 *
 * - TOTP：时间步长
 * - HOTP：持久化计数器
 * - STEAM：Steam 字符集
 */
object OtpCodeEngine {

    data class Result(
        val code: String,
        val remaining: Int,
        val progress: Float
    )

    fun compute(
        type: String,
        secret: String,
        period: Int,
        digits: Int,
        algorithm: String,
        counter: Long,
        nowSeconds: Long = System.currentTimeMillis() / 1000
    ): Result = when (type.uppercase()) {
        TotpItem.TYPE_HOTP -> Result(
            code = runCatching { HotpEngine.generate(secret, counter, digits, algorithm) }
                .getOrDefault("------"),
            remaining = 0,
            progress = 0f
        )
        TotpItem.TYPE_STEAM -> Result(
            code = runCatching { SteamOtpEngine.generate(secret, nowSeconds, period) }
                .getOrDefault("-----"),
            remaining = TotpEngine.remainingSeconds(period, nowSeconds),
            progress = TotpEngine.progress(period, nowSeconds)
        )
        else -> Result(
            code = runCatching { TotpEngine.generate(secret, nowSeconds, period, digits, algorithm) }
                .getOrDefault("------"),
            remaining = TotpEngine.remainingSeconds(period, nowSeconds),
            progress = TotpEngine.progress(period, nowSeconds)
        )
    }
}