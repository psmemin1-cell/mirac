package com.mirac.namazvakti.ui.quran

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.Ayah
import com.mirac.namazvakti.quran.QuranText

/** Rub' el hizb, drawn before the ayah a hizb quarter starts with. */
const val HIZB_MARK = "\u06DE"

/** Place of sajda, drawn after a sajda ayah's number. */
const val SAJDA_MARK = "\u06E9"

private val QUARTERS = arrayOf("", "¼", "½", "¾")

/** "5. hizb ½" for zero-based quarter [q]. */
@Composable
fun hizbLabel(q: Int): String = stringResource(R.string.quran_hizb, q / 4 + 1, QUARTERS[q % 4]).trim()

/**
 * The small line at the top of a mushaf page: juz and hizb (the quarter that starts on this page
 * if any, else the one the page opens in) and a sajda chip when the page holds a sajda ayah.
 */
@Composable
fun PageMarks(text: QuranText, page: Int, ayahs: List<Ayah>, colors: ReaderColors, modifier: Modifier = Modifier) {
    val starting = ayahs.firstNotNullOfOrNull { text.quarterStartingAt(it.index) }
    val quarter = starting ?: text.quarterOf(ayahs.first().index)
    val sajda = ayahs.any { text.isSajda(it.index) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.quran_juz, text.juzOfPage(page)) + " · " +
                (if (starting != null) "$HIZB_MARK " else "") + hizbLabel(quarter),
            style = MaterialTheme.typography.labelMedium,
            color = if (starting != null) colors.accent else colors.muted,
            fontWeight = if (starting != null) FontWeight.Bold else null,
        )
        if (sajda) {
            Text(
                "$SAJDA_MARK " + stringResource(R.string.quran_sajda_short),
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.card)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Remembers the fitted size per page so the search runs once, not on every recomposition. */
private class FitCache {
    var constraints: Constraints? = null
    var key: Any? = null
    var size: Float = 0f
}

/**
 * Lays out [content] at the largest text size (in half-sp steps between [minSp] and [maxSp]) whose
 * height still fits the available height, so one mushaf page fills the screen without scrolling.
 * The result is vertically centred; pages too long even at [minSp] are top-aligned and clipped.
 */
@Composable
fun FitToHeight(key: Any, minSp: Float, maxSp: Float, modifier: Modifier = Modifier, content: @Composable (Float) -> Unit) {
    val cache = remember { FitCache() }
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        fun heightAt(halfSp: Int): Int =
            subcompose("probe$halfSp") { content(halfSp / 2f) }.sumOf { it.measure(loose).height }

        val size = if (cache.constraints == constraints && cache.key == key) {
            cache.size
        } else {
            var lo = (minSp * 2).toInt()
            var hi = (maxSp * 2).toInt()
            var best = lo
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (heightAt(mid) <= constraints.maxHeight) {
                    best = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            (best / 2f).also {
                cache.constraints = constraints
                cache.key = key
                cache.size = it
            }
        }
        val placeables = subcompose("page") { content(size) }.map { it.measure(loose) }
        val total = placeables.sumOf { it.height }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = ((constraints.maxHeight - total) / 2).coerceAtLeast(0)
            placeables.forEach {
                it.place(0, y)
                y += it.height
            }
        }
    }
}

/** Hides the status and navigation bars while [hidden]; a swipe from the edge shows them briefly. */
@Composable
fun SystemBarsHidden(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, hidden) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hidden) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
