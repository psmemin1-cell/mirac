package com.mirac.namazvakti.wear

import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.TypeBuilders
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import java.time.Instant

/**
 * The swipe-in tile: the next prayer's name and time large, a live countdown under it, and the
 * day's six times. One timeline entry per period, so the highlight moves on exactly on time.
 */
class PrayerTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        done(tile(System.currentTimeMillis()))

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> =
        done(ResourceBuilders.Resources.Builder().setVersion(RESOURCES).build())

    private fun tile(now: Long): TileBuilders.Tile {
        val t = WatchTimes.load(this)
        val timeline = TimelineBuilders.Timeline.Builder()
        val first = t?.nextIndex(now) ?: -1
        if (t == null || first < 0) {
            timeline.addTimelineEntry(entry(message(getString(R.string.no_data)), null, null))
        } else {
            val last = minOf(t.times.size - 1, first + ENTRIES)
            for (i in first..last) {
                val start = if (i == first) null else t.times[i - 1]
                // The final entry stays until fresh data arrives rather than going blank.
                val end = if (i == last) null else t.times[i]
                timeline.addTimelineEntry(entry(layout(t, i), start, end))
            }
        }
        return TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES)
            .setTileTimeline(timeline.build())
            .setFreshnessIntervalMillis(FRESHNESS_MS)
            .build()
    }

    private fun entry(root: LayoutElement, start: Long?, end: Long?): TimelineBuilders.TimelineEntry {
        val b = TimelineBuilders.TimelineEntry.Builder()
            .setLayout(LayoutElementBuilders.Layout.Builder().setRoot(root).build())
        if (start != null || end != null) {
            val v = TimelineBuilders.TimeInterval.Builder()
            start?.let(v::setStartMillis)
            end?.let(v::setEndMillis)
            b.setValidity(v.build())
        }
        return b.build()
    }

    private fun layout(t: WatchTimes, index: Int): LayoutElement {
        val prayer = t.prayerOf(index)
        val at = t.times[index]
        val column = Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text(t.city, 11f, MUTED))
            .addContent(text(getString(R.string.tile_label, prayerName(prayer)), 14f, ACCENT, bold = true))
            .addContent(text(t.clock(at), 38f, INK, bold = true))
            .addContent(countdown(at))
            .addContent(Spacer.Builder().setHeight(dp(6f)).build())
            .addContent(grid(t, index))
            .build()
        return root(column)
    }

    /** "1 sa 20 dk" ticking on the watch itself, rounded up like the phone's countdown. */
    private fun countdown(at: Long): LayoutElement {
        val left = DynamicInstant.platformTimeWithSecondsPrecision()
            .durationUntil(DynamicInstant.withSecondsPrecision(Instant.ofEpochMilli(at + ROUND_UP_MS)))
        val hours = left.toIntHours()
        val minutes = left.getMinutesPart()
        val hm = hours.format()
            .concat(DynamicString.constant(" " + getString(R.string.unit_hour) + " "))
            .concat(minutes.format())
            .concat(DynamicString.constant(" " + getString(R.string.unit_minute)))
        val m = minutes.format().concat(DynamicString.constant(" " + getString(R.string.unit_minute)))
        val dynamic = DynamicString.onCondition(hours.gt(0)).use(hm).elseUse(m)
        // Renderers older than Wear OS 4 cannot tick; they just leave the line out.
        val fallback = ""
        return Text.Builder()
            .setText(TypeBuilders.StringProp.Builder(fallback).setDynamicValue(dynamic).build())
            .setLayoutConstraintsForDynamicText(TypeBuilders.StringLayoutConstraint.Builder("00 sa 00 dk").build())
            .setFontStyle(style(13f, MUTED, bold = false))
            .build()
    }

    /** The day's six times in two rows of three; the coming one in the accent color. */
    private fun grid(t: WatchTimes, index: Int): LayoutElement {
        val day = t.dayOf(index)
        val next = t.prayerOf(index)
        val col = Column.Builder().setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
        for (r in 0 until 2) {
            val row = Row.Builder()
            for (c in 0 until 3) {
                val i = r * 3 + c
                val color = if (i == next) ACCENT else INK
                row.addContent(
                    Column.Builder()
                        .setWidth(dp(CELL_DP))
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .addContent(text(prayerName(i), 9f, if (i == next) ACCENT else MUTED))
                        .addContent(text(t.clock(day[i]), 12f, color, bold = i == next))
                        .build(),
                )
            }
            col.addContent(row.build())
        }
        return col.build()
    }

    private fun message(s: String) = root(text(s, 13f, INK))

    private fun root(content: LayoutElement): LayoutElement {
        val open = ModifiersBuilders.Clickable.Builder()
            .setId("open")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(MainActivity::class.java.name)
                            .build(),
                    )
                    .build(),
            )
            .build()
        return Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(open).build())
            .addContent(content)
            .build()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false): LayoutElement =
        Text.Builder().setText(s).setMaxLines(1).setFontStyle(style(size, color, bold)).build()

    private fun style(size: Float, color: Int, bold: Boolean) = FontStyle.Builder()
        .setSize(sp(size))
        .setColor(argb(color))
        .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL)
        .build()

    private companion object {
        const val RESOURCES = "1"
        const val ENTRIES = 24
        const val FRESHNESS_MS = 6 * 60 * 60 * 1000L
        const val ROUND_UP_MS = 59_000L
        const val CELL_DP = 46f
        const val INK = 0xFFFFFFFF.toInt()
        const val MUTED = 0xFFB0B5BA.toInt()
        const val ACCENT = 0xFFE0B25C.toInt()

        fun <T> done(value: T): ListenableFuture<T> = CallbackToFutureAdapter.getFuture { it.set(value) }
    }
}
