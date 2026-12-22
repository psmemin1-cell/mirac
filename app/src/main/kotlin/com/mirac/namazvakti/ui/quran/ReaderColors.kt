package com.mirac.namazvakti.ui.quran

import android.content.res.AssetManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.QuranFontChoice
import com.mirac.namazvakti.quran.ReaderTheme
import com.mirac.namazvakti.ui.theme.LocalAppColors

/** Colors of the reading page, chosen independently of the app palette. */
@Immutable
data class ReaderColors(
    val paper: Color,
    val ink: Color,
    /** Ayah-end numbers and other ornaments. */
    val accent: Color,
    val muted: Color,
    /** Background of meal cards and surah headers. */
    val card: Color,
    val cardBorder: Color,
    val dark: Boolean,
)

private fun fixed(paper: Long, ink: Long, accent: Long, muted: Long, card: Long, border: Long, dark: Boolean) =
    ReaderColors(Color(paper), Color(ink), Color(accent), Color(muted), Color(card), Color(border), dark)

@Composable
fun readerColors(theme: ReaderTheme): ReaderColors = when (theme) {
    ReaderTheme.AUTO -> {
        val c = MaterialTheme.colorScheme
        ReaderColors(
            c.background, c.onBackground, c.primary, c.onSurfaceVariant,
            c.primaryContainer, c.primary.copy(alpha = 0.4f), LocalAppColors.current.dark,
        )
    }
    ReaderTheme.WHITE -> fixed(0xFFFFFFFF, 0xFF111111, 0xFF1F6F5C, 0xFF6B6B6B, 0xFFF1F5F3, 0xFFB7CEC6, false)
    ReaderTheme.CREAM -> fixed(0xFFFBF5E6, 0xFF2B2118, 0xFF9A6B1E, 0xFF7A6A55, 0xFFF3E8CC, 0xFFD9C39A, false)
    ReaderTheme.SEPIA -> fixed(0xFFEBDDC2, 0xFF3A2A1A, 0xFF8A4F1C, 0xFF6E5A44, 0xFFDFCCA8, 0xFFBFA478, false)
    ReaderTheme.GREEN -> fixed(0xFFE4F0E2, 0xFF13261A, 0xFF2E7D4F, 0xFF55705E, 0xFFD3E6D0, 0xFF9CC3A2, false)
    ReaderTheme.NIGHT -> fixed(0xFF1E2327, 0xFFE3DED3, 0xFFD9B26A, 0xFF9AA0A4, 0xFF2A3136, 0xFF46525A, true)
    ReaderTheme.BLACK -> fixed(0xFF000000, 0xFFCFCBC2, 0xFFC9A45C, 0xFF8A8A8A, 0xFF121212, 0xFF333333, true)
}

private val amiri = FontFamily(Font(R.font.amiri_quran))
private val scheherazade = FontFamily(Font(R.font.scheherazade_new))
private val notoNaskh = FontFamily(Font(R.font.noto_naskh_arabic))

/** Present only in personal builds; see [QuranFontChoice.HAMDULLAH]. */
private const val HAMDULLAH_ASSET = "fonts/hamdullah.ttf"

@Volatile private var hamdullah: FontFamily? = null

private fun hamdullahFamily(assets: AssetManager): FontFamily? = hamdullah ?: run {
    val present = runCatching { assets.list("fonts")?.contains("hamdullah.ttf") == true }.getOrDefault(false)
    if (present) FontFamily(Font(HAMDULLAH_ASSET, assets)).also { hamdullah = it } else null
}

/** The typefaces this build can offer, in menu order. */
@Composable
fun availableQuranFonts(): List<QuranFontChoice> {
    val assets = LocalContext.current.assets
    return remember(assets) {
        QuranFontChoice.entries.filter { it != QuranFontChoice.HAMDULLAH || hamdullahFamily(assets) != null }
    }
}

/** The saved choice, or Amiri when it names a typeface this build does not ship. */
@Composable
fun QuranFontChoice.effective(): QuranFontChoice =
    if (this in availableQuranFonts()) this else QuranFontChoice.AMIRI

@Composable
fun QuranFontChoice.family(): FontFamily = when (this) {
    QuranFontChoice.AMIRI -> amiri
    QuranFontChoice.SCHEHERAZADE -> scheherazade
    QuranFontChoice.NOTO_NASKH -> notoNaskh
    QuranFontChoice.HAMDULLAH -> hamdullahFamily(LocalContext.current.assets) ?: amiri
}

