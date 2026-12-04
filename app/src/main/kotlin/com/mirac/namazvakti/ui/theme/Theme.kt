package com.mirac.namazvakti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.mirac.namazvakti.data.ColorPalette
import com.mirac.namazvakti.data.ThemeMode

// Fixed palettes rather than wallpaper-derived dynamic color: the look is part of the product.
private fun scheme(t: Tones, dark: Boolean) = base(t, dark).copy(
    // Slots Material would otherwise fill from its purple baseline (segmented buttons, dialogs).
    secondaryContainer = Color(t.primaryContainer),
    onSecondaryContainer = Color(t.onPrimaryContainer),
    tertiary = Color(t.primary),
    surfaceContainerLowest = Color(t.surface),
    surfaceContainerLow = Color(t.surfaceContainer),
    surfaceContainerHigh = Color(Palettes.mix(t.surface, t.primary, 0.08f)),
    surfaceContainerHighest = Color(Palettes.mix(t.surface, t.primary, 0.12f)),
    surfaceTint = Color(t.primary),
)

private fun base(t: Tones, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = Color(t.primary), onPrimary = Color(t.onPrimary),
        primaryContainer = Color(t.primaryContainer), onPrimaryContainer = Color(t.onPrimaryContainer),
        secondary = Color(t.bar), onSecondary = Color.White,
        background = Color(t.background), onBackground = Color(t.ink),
        surface = Color(t.surface), onSurface = Color(t.ink),
        surfaceVariant = Color(t.surfaceVariant), onSurfaceVariant = Color(t.onSurfaceVariant),
        surfaceContainer = Color(t.surfaceContainer),
        outline = Color(t.outline), outlineVariant = Color(t.outlineVariant),
    )
} else {
    lightColorScheme(
        primary = Color(t.primary), onPrimary = Color(t.onPrimary),
        primaryContainer = Color(t.primaryContainer), onPrimaryContainer = Color(t.onPrimaryContainer),
        secondary = Color(t.bar), onSecondary = Color.White,
        background = Color(t.background), onBackground = Color(t.ink),
        surface = Color(t.surface), onSurface = Color(t.ink),
        surfaceVariant = Color(t.surfaceVariant), onSurfaceVariant = Color(t.onSurfaceVariant),
        surfaceContainer = Color(t.surfaceContainer),
        outline = Color(t.outline), outlineVariant = Color(t.outlineVariant),
        error = Color(0xFFB3261E), errorContainer = Color(0xFFFBE1DE), onErrorContainer = Color(0xFF5C1410),
    )
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun AppTheme(mode: ThemeMode, palette: ColorPalette = ColorPalette.TEAL, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val t = Palettes.tones(palette, dark)
    val app = AppColors(Color(t.bar), Color(t.onBar), Color(t.barButton), Color(t.ink), dark)
    CompositionLocalProvider(LocalAppColors provides app) {
        MaterialTheme(colorScheme = scheme(t, dark), content = content)
    }
}
