package com.mirac.namazvakti

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.work.Configuration
import com.mirac.namazvakti.notify.NotificationChannels
import com.mirac.namazvakti.schedule.RefreshWorker
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Implements [Configuration.Provider] so WorkManager initializes on first use instead of via
 * the startup ContentProvider (one less provider at cold start; also works under Robolectric).
 */
class App : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()


    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensure(this)
        RefreshWorker.ensureScheduled(this)

        // Any settings or location change re-arms alarms at once; the initial value is skipped
        // because every entry point (activity start, receivers, worker) reschedules itself.
        container.scope.launch {
            container.settings.settings.drop(1).collect { container.scheduler.rescheduleAll() }
        }

        // SCREEN_ON can't be received from the manifest; it only reaches runtime receivers. When
        // the user wakes the phone, Doze may have deferred the minute chain: redraw immediately.
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val pending = goAsync()
                    container.scope.launch {
                        try {
                            container.scheduler.rescheduleAll()
                        } finally {
                            pending.finish()
                        }
                    }
                }
            },
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    companion object {
        fun container(context: Context): AppContainer = (context.applicationContext as App).container
    }
}
