package com.mirac.namazvakti.notify

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat

/**
 * Renders "minutes left" as a status-bar small icon. Vector drawables can't hold runtime text,
 * so each value is drawn into a bitmap once and cached (at most 60 distinct icons exist).
 *
 * The system tints status-bar icons from the alpha channel only, so the digits are drawn plain
 * opaque white and the result stays legible on both light and dark status bars.
 */
class CountdownIconFactory(density: Float) {

    private val sizePx = (ICON_DP * density).toInt().coerceAtLeast(MIN_PX)
    private val cache = LruCache<Int, IconCompat>(CACHE_SIZE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun icon(minutes: Int): IconCompat {
        val value = minutes.coerceIn(0, MAX_VALUE)
        return cache.get(value) ?: IconCompat.createWithBitmap(render(value)).also { cache.put(value, it) }
    }

    /** Exposed for tests: the raw bitmap before wrapping. */
    internal fun render(value: Int): Bitmap {
        // ARGB_8888 rather than ALPHA_8: some launchers/OEM status bars mis-render ALPHA_8.
        val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val text = value.toString()
        val box = sizePx * BOX_FRACTION
        paint.textSize = fitTextSize(text, box)
        val canvas = Canvas(bitmap)
        val fm = paint.fontMetrics
        // Center on the glyph box rather than the baseline so 1- and 2-digit values line up.
        val y = sizePx / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, sizePx / 2f, y, paint)
        return bitmap
    }

    /**
     * Largest size whose width fits [box] and whose cap height fits too. Measured, not a fixed
     * sp value, so single digits get big and two digits still fit side by side.
     */
    internal fun fitTextSize(text: String, box: Float): Float {
        paint.textSize = REFERENCE_SIZE
        val width = paint.measureText(text)
        val fm = paint.fontMetrics
        val height = fm.descent - fm.ascent
        val byWidth = REFERENCE_SIZE * box / width
        val byHeight = REFERENCE_SIZE * box / (height * CAP_HEIGHT_RATIO)
        return minOf(byWidth, byHeight)
    }

    private companion object {
        const val ICON_DP = 24f
        const val MIN_PX = 24
        const val BOX_FRACTION = 0.96f
        const val REFERENCE_SIZE = 100f
        // Digits occupy roughly the ascent part of the font box; lets single digits fill the icon.
        const val CAP_HEIGHT_RATIO = 0.72f
        const val MAX_VALUE = 99
        const val CACHE_SIZE = 60
    }
}
