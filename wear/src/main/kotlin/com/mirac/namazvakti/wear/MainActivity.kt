package com.mirac.namazvakti.wear

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable

/** Today's six times, the next one highlighted; the tile and complication are the main surfaces. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
    }

    override fun onResume() {
        super.onResume()
        render()
        // Catch up in case the listener missed an update while the app was not installed yet.
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(WatchTimes.PATH).build()
        Wearable.getDataClient(this).getDataItems(uri).addOnSuccessListener { items ->
            items.forEach { PhoneDataService.store(this, it) }
            val any = items.count > 0
            items.release()
            if (any) {
                PhoneDataService.refreshSurfaces(this)
                render()
            }
        }
    }

    private fun render() {
        val t = WatchTimes.load(this)
        val now = System.currentTimeMillis()
        val next = t?.nextIndex(now) ?: -1
        val city = findViewById<TextView>(R.id.city)
        val rows = findViewById<LinearLayout>(R.id.rows)
        val empty = findViewById<TextView>(R.id.empty)
        rows.removeAllViews()
        if (t == null || next < 0) {
            city.visibility = View.GONE
            empty.visibility = View.VISIBLE
            return
        }
        empty.visibility = View.GONE
        city.visibility = View.VISIBLE
        city.text = t.city
        val day = t.dayOf(next)
        val highlight = t.prayerOf(next)
        day.forEachIndexed { i, at ->
            val row = layoutInflater.inflate(R.layout.row_time, rows, false)
            row.findViewById<TextView>(R.id.name).text = prayerName(i)
            row.findViewById<TextView>(R.id.time).text = t.clock(at)
            row.isActivated = i == highlight
            rows.addView(row)
        }
    }
}
