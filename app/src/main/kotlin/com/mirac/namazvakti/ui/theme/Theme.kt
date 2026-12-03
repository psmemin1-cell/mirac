package com.mirac.namazvakti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mirac.namazvakti.data.ThemeMode

// Fixed teal palette rather than wallpaper-derived dynamic color: the look is part of the product.
private val LightColors = lightColorScheme(
    primary = Color(0xFF26A9AC),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F5F5),
    onPrimaryContainer = Color(0xFF0E3B3C),
    secondary = Color(0xFF3B8686),
    onSecondary = Color.White,
    background = Color(0xFFE6F2F2),
    onBackground = Color(0xFF16282E),
    surface = Color.White,
    onSurface = Color(0xFF16282E),
    surfaceVariant = Color(0xFFF1F8F8),
    onSurfaceVariant = Color(0xFF5B6E74),
    surfaceContainer = Color(0xFFF4FAFA),
    outline = Color(0xFF9CC8C8),
    outlineVariant = Color(0xFFD2E8E8),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFBE1DE),
    onErrorContainer = Color(0xFF5C1410),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FCFD1),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF173E40),
    onPrimaryContainer = Color(0xFFC9F1F1),
    secondary = Color(0xFF1E4C4D),
    onSecondary = Color.White,
    background = Color(0xFF0C1618),
    onBackground = Color(0xFFE3EEEE),
    surface = Color(0xFF132124),
    onSurface = Color(0xFFE3EEEE),
    surfaceVariant = Color(0xFF1A2C30),
    onSurfaceVariant = Color(0xFF9DB3B6),
    surfaceContainer = Color(0xFF172729),
    outline = Color(0xFF3F6669),
    outlineVariant = Color(0xFF26403F),
)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun AppTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val app = if (dark) {
        AppColors(Color(0xFF1E4C4D), Color.White, Color(0x26FFFFFF), Color(0xFFEAF4F4), dark = true)
    } else {
        AppColors(Color(0xFF3B8686), Color.White, Color(0x33FFFFFF), Color(0xFF16282E), dark = false)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAppColors provides app) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
