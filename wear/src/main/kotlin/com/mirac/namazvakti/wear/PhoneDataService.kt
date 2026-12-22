package com.mirac.namazvakti.wear

import android.content.ComponentName
import android.content.Context
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester

/** Receives the times the phone app pushes through the Wearable Data Layer. */
class PhoneDataService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        events.forEach { e ->
            if (e.dataItem.uri.path != WatchTimes.PATH) return@forEach
            if (e.type == DataEvent.TYPE_DELETED) {
                WatchTimes.save(this, null, null, null)
            } else {
                store(this, e.dataItem)
            }
        }
        refreshSurfaces(this)
    }

    companion object {
        fun store(context: Context, item: DataItem) {
            val map = DataMapItem.fromDataItem(item).dataMap
            WatchTimes.save(
                context,
                map.getString(WatchTimes.KEY_CITY),
                map.getString(WatchTimes.KEY_ZONE),
                map.getLongArray(WatchTimes.KEY_TIMES),
            )
        }

        /** Tile and complications re-read the stored times. */
        fun refreshSurfaces(context: Context) {
            runCatching { TileService.getUpdater(context).requestUpdate(PrayerTileService::class.java) }
            runCatching {
                ComplicationDataSourceUpdateRequester
                    .create(context, ComponentName(context, NextPrayerComplicationService::class.java))
                    .requestUpdateAll()
            }
        }
    }
}
