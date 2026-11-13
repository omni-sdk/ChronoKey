package com.chronokey.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 主题模式：跟随系统 / 浅色 / 深色。
 *
 * 用 StateFlow 承载当前值，设置页修改后 Compose 立即重组，无需重启应用。
 * 落盘仍走 SharedPreferences，进程重启后由 [ensureLoaded] 恢复。
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

object ThemeStore {
    private const val PREF = "chronokey_settings"
    private const val KEY = "theme_mode"

    private val _mode = MutableStateFlow(ThemeMode.SYSTEM)
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    private var loaded = false

    /**
     * 从磁盘恢复主题。进程启动时调用一次，之后以内存状态为准。
     * 幂等：重复调用不会覆盖用户刚改的值。
     */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, ThemeMode.SYSTEM.name)
        _mode.value = runCatching { ThemeMode.valueOf(saved ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    /** 设置主题，同时更新内存状态与磁盘，触发界面立即重组。 */
    fun set(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY, mode.name).apply()
        _mode.value = mode
    }

    /** 读取当前值（供设置页初始化勾选状态）。 */
    fun current(): ThemeMode = _mode.value
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF386A20),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7F397),
    onPrimaryContainer = Color(0xFF0B2000),
    secondary = Color(0xFF55624C),
    surface = Color(0xFFF7FBF1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9BD67E),
    onPrimary = Color(0xFF0F3900),
    primaryContainer = Color(0xFF23510A),
    onPrimaryContainer = Color(0xFFB7F397),
    secondary = Color(0xFFBDCBB0),
    surface = Color(0xFF11140E)
)

@Composable
fun ChronoKeyTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}