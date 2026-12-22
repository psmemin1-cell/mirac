package com.mirac.namazvakti

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.mirac.namazvakti.data.CityRepository
import com.mirac.namazvakti.data.LocationRepository
import com.mirac.namazvakti.data.SettingsRepository
import com.mirac.namazvakti.notify.CountdownIconFactory
import com.mirac.namazvakti.notify.OngoingCountdown
import com.mirac.namazvakti.notify.ReminderNotifier
import com.mirac.namazvakti.quran.QuranRepository
import com.mirac.namazvakti.quran.QuranStore
import com.mirac.namazvakti.schedule.Mirrors
import com.mirac.namazvakti.schedule.PrayerScheduler
import com.mirac.namazvakti.wear.WearSync
import com.mirac.namazvakti.widget.PrayerWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.Clock

private val Context.settingsStore by preferencesDataStore(name = "settings")
private val Context.quranStore by preferencesDataStore(name = "quran")

/** Hand-wired object graph; small enough that a DI framework would only add weight. */
class AppContainer(context: Context, val clock: Clock = Clock.System) {
    private val app = context.applicationContext
    val appContext: Context get() = app

    /** Outlives screens and receivers' goAsync() windows; work here must be short. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(app.settingsStore)
    val cities = CityRepository(app.assets)
    val location = LocationRepository(app, cities, settings)
    val notifier = ReminderNotifier(app)
    val countdown = OngoingCountdown(app, CountdownIconFactory(app.resources.displayMetrics.density))
    val quran = QuranStore(app.quranStore)
    val quranText = QuranRepository(app.assets)
    val scheduler = PrayerScheduler(app, settings, clock, countdown, mirrors = Mirrors(PrayerWidgets(app), WearSync(app)))
}
