package com.mirac.namazvakti.schedule

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mirac.namazvakti.App
import java.util.concurrent.TimeUnit

/**
 * Daily safety net next to the 00:01 exact alarm. Some OEM battery managers drop exact alarms;
 * JobScheduler usually survives them. Both call the same idempotent rescheduleAll().
 */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        App.container(applicationContext).scheduler.rescheduleAll()
        return Result.success()
    }

    companion object {
        private const val NAME = "daily-refresh"

        fun ensureScheduled(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
