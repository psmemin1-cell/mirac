package com.mirac.namazvakti.ui.theme

import com.mirac.namazvakti.data.ColorPalette

/**
 * Plain ARGB tones for one palette in one brightness. Kept free of Compose so the widget and
 * the countdown notification (RemoteViews) can use the same colors as the app.
 */
data class Tones(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val bar: Int,
    val onBar: Int,
    val barButton: Int,
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val surfaceContainer: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val outlineVariant: Int,
    val ink: Int,
)

/** Four hand-picked seeds per palette; every other tone is derived so palettes stay consistent. */
private data class Seeds(val primary: Int, val bar: Int, val darkPrimary: Int, val darkBar: Int)

object Palettes {
    private val seeds = mapOf(
        ColorPalette.TEAL to Seeds(0xFF26A9AC.toInt(), 0xFF3B8686.toInt(), 0xFF4FCFD1.toInt(), 0xFF1E4C4D.toInt()),
        ColorPalette.OCEAN to Seeds(0xFF2F7FE0.toInt(), 0xFF2B5C9E.toInt(), 0xFF7AB4FF.toInt(), 0xFF1C3A63.toInt()),
        ColorPalette.EMERALD to Seeds(0xFF2E9E5B.toInt(), 0xFF2F6F4E.toInt(), 0xFF6FD69A.toInt(), 0xFF1B4430.toInt()),
        ColorPalette.NIGHT to Seeds(0xFF5B5FC7.toInt(), 0xFF3E3F8F.toInt(), 0xFFA3A6FF.toInt(), 0xFF26275A.toInt()),
        ColorPalette.LAVENDER to Seeds(0xFF8E57C9.toInt(), 0xFF63408F.toInt(), 0xFFC9A3F5.toInt(), 0xFF3C2757.toInt()),
        ColorPalette.AMBER to Seeds(0xFFD9741A.toInt(), 0xFF9E5420.toInt(), 0xFFFFB36B.toInt(), 0xFF5C3216.toInt()),
        ColorPalette.ROSE to Seeds(0xFFD04C7A.toInt(), 0xFF973859.toInt(), 0xFFFF97BA.toInt(), 0xFF5A2238.toInt()),
        ColorPalette.GRAPHITE to Seeds(0xFF4F7183.toInt(), 0xFF3E4A52.toInt(), 0xFFA8BCC8.toInt(), 0xFF263036.toInt()),
    )

    fun tones(palette: ColorPalette, dark: Boolean): Tones {
        val s = seeds.getValue(palette)
        return if (dark) dark(s) else light(s)
    }

    private fun light(s: Seeds) = Tones(
        primary = s.primary,
        onPrimary = WHITE,
        primaryContainer = mix(WHITE, s.primary, 0.12f),
        onPrimaryContainer = mix(BLACK, s.primary, 0.35f),
        bar = s.bar,
        onBar = WHITE,
        barButton = 0x33FFFFFF,
        background = mix(WHITE, s.bar, 0.12f),
        surface = WHITE,
        surfaceVariant = mix(WHITE, s.primary, 0.06f),
        surfaceContainer = mix(WHITE, s.primary, 0.045f),
        onSurfaceVariant = mix(0xFF56606A.toInt(), s.bar, 0.25f),
        outline = mix(WHITE, s.primary, 0.45f),
        outlineVariant = mix(WHITE, s.primary, 0.2f),
        ink = mix(0xFF111A1E.toInt(), s.bar, 0.18f),
    )

    private fun dark(s: Seeds): Tones {
        val surface = mix(0xFF0E1214.toInt(), s.darkBar, 0.3f)
        return Tones(
            primary = s.darkPrimary,
            onPrimary = mix(BLACK, s.darkPrimary, 0.25f),
            primaryContainer = mix(surface, s.darkPrimary, 0.16f),
            onPrimaryContainer = mix(WHITE, s.darkPrimary, 0.25f),
            bar = s.darkBar,
            onBar = WHITE,
            barButton = 0x26FFFFFF,
            background = mix(0xFF07090A.toInt(), s.darkBar, 0.22f),
            surface = surface,
            surfaceVariant = mix(surface, s.darkPrimary, 0.06f),
            surfaceContainer = mix(surface, s.darkPrimary, 0.04f),
            onSurfaceVariant = mix(0xFFA2AAAD.toInt(), s.darkPrimary, 0.15f),
            outline = mix(surface, s.darkPrimary, 0.4f),
            outlineVariant = mix(surface, s.darkPrimary, 0.16f),
            ink = mix(WHITE, s.darkPrimary, 0.06f),
        )
    }

    /** Linear blend of two opaque colors: t = 0 gives [a], t = 1 gives [b]. */
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * t + 0.5f).toInt().coerceIn(0, 255) shl shift
        }
        return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
    }

    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()
}
