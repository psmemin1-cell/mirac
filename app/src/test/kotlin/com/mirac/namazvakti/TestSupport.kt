package com.mirac.namazvakti

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.mirac.namazvakti.data.SettingsRepository
import com.mirac.namazvakti.schedule.AlarmSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.nio.file.Files
import kotlin.time.Instant

fun tempSettings(): SettingsRepository {
    val dir = Files.createTempDirectory("nv").toFile()
    val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + SupervisorJob())) {
        File(dir, "settings.preferences_pb")
    }
    return SettingsRepository(store)
}

class RecordingAlarms(private val exact: Boolean = true) : AlarmSink {
    val armed = sortedMapOf<Int, Instant>()
    var cancels = 0
    override fun set(code: Int, at: Instant) {
        armed[code] = at
    }
    override fun cancel(code: Int) {
        cancels++
        armed.remove(code)
    }
    override fun canScheduleExact() = exact
}
