package com.mirac.namazvakti.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** App-specific colors Material's scheme has no slot for (the teal header bar). */
@Immutable
data class AppColors(val bar: Color, val onBar: Color, val barButton: Color, val ink: Color, val dark: Boolean)

val LocalAppColors = staticCompositionLocalOf {
    AppColors(Color(0xFF3B8686), Color.White, Color(0x33FFFFFF), Color(0xFF16282E), dark = false)
}
