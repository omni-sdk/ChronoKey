package com.chronokey.domain

import com.chronokey.data.local.HwKeyItem
import com.chronokey.data.local.TotpItem

/**
 * 凭据健康检查。
 *
 * 检查项：
 * - 无备用：同一发行方只有一条 OTP 凭据
 * - 长期未使用：超过 180 天未使用
 * - 硬件密钥到期：rotateAt 已过
 * - 硬件密钥丢失未处理
 */
object HealthChecker {

    data class Issue(
        val severity: Severity,
        val title: String,
        val detail: String
    )

    enum class Severity { INFO, WARN, DANGER }

    private const val STALE_DAYS = 180L
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun check(tokens: List<TotpItem>, hwKeys: List<HwKeyItem>): List<Issue> {
        val issues = mutableListOf<Issue>()
        val now = System.currentTimeMillis()

        // 同一发行方只有一条 OTP，视为无备用
        val byIssuer = tokens.groupBy { it.issuer.lowercase() }
        byIssuer.forEach { (issuer, list) ->
            if (issuer.isNotBlank() && list.size == 1) {
                issues += Issue(
                    Severity.INFO,
                    "缺少备用凭据",
                    "$issuer 只有 1 条 OTP 凭据，建议配置备用"
                )
            }
        }

        // 长期未使用
        tokens.forEach { t ->
            if (t.lastUsedAt > 0 && now - t.lastUsedAt > STALE_DAYS * DAY_MS) {
                val days = (now - t.lastUsedAt) / DAY_MS
                issues += Issue(
                    Severity.INFO,
                    "长期未使用",
                    "${t.issuer} / ${t.account} 已 $days 天未使用"
                )
            }
        }

        // 硬件密钥轮换与丢失
        hwKeys.forEach { k ->
            if (k.lost) {
                issues += Issue(Severity.DANGER, "硬件密钥已丢失", "${k.model} ${k.serial} 请尽快移除绑定")
            }
            if (k.rotateAt > 0 && k.rotateAt < now) {
                issues += Issue(Severity.WARN, "硬件密钥需轮换", "${k.model} 轮换日期已过")
            }
        }
        return issues
    }
}