package com.chronokey.security

import android.content.Context

/**
 * 轻量设置存储（非敏感开关）。使用 SharedPreferences，不含任何密钥。
 */
object Settings {

    private const val PREF = "chronokey_settings"
    private const val KEY_APP_LOCK = "app_lock_enabled"
    private const val KEY_CLIP_CLEAR = "clip_clear_enabled"
    private const val KEY_CLIP_SECONDS = "clip_clear_seconds"
    private const val KEY_HIDE_CODES = "hide_codes"

    private fun sp(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun isAppLockEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_APP_LOCK, false)

    fun setAppLockEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_APP_LOCK, enabled).apply()
    }

    fun isClipClearEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_CLIP_CLEAR, true)

    fun setClipClearEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_CLIP_CLEAR, enabled).apply()
    }

    fun clipClearSeconds(context: Context): Int =
        sp(context).getInt(KEY_CLIP_SECONDS, 30)

    fun setClipClearSeconds(context: Context, seconds: Int) {
        sp(context).edit().putInt(KEY_CLIP_SECONDS, seconds).apply()
    }

    /** 隐藏验证码：开启后列表只显示掩码，防止旁人窥屏。默认关闭，显示实际数字。 */
    fun isHideCodesEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_HIDE_CODES, false)

    fun setHideCodesEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_HIDE_CODES, enabled).apply()
    }
}