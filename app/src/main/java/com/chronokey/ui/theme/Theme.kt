package com.chronokey.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}