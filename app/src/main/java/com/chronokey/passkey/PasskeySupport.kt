package com.chronokey.passkey

import android.os.Build
import com.chronokey.BuildConfig

/**
 * Passkey 可用性判定。
 *
 * 约束（需求第四节）：
 * - FIDO 通行密钥功能最低 Android 14（API 34），低于该版本隐藏入口，只保留 TOTP
 * - 编译开关 PASSKEY_ENABLED 可整体关闭 Passkey 模块，打纯 TOTP 包
 */
object PasskeySupport {

    /** 编译期开关 + 系统版本双重判定。 */
    fun isAvailable(): Boolean =
        BuildConfig.PASSKEY_ENABLED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    /** 用于设置页展示不可用原因。 */
    fun unavailableReason(): String? = when {
        !BuildConfig.PASSKEY_ENABLED -> "当前安装包未启用通行密钥模块"
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            "通行密钥需要 Android 14 及以上，当前系统版本不支持"
        else -> null
    }
}