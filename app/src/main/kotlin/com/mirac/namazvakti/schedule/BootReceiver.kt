package com.mirac.namazvakti.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirac.namazvakti.App
import kotlinx.coroutines.launch

/**
 * AlarmManager forgets everything on reboot, app update, and silently mis-times alarms after a
 * manual clock or zone change. Each of those broadcasts lands here and re-arms from scratch.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val container = App.container(context)
        val pending = goAsync()
        container.scope.launch {
            try {
                container.scheduler.rescheduleAll()
                RefreshWorker.ensureScheduled(context)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
