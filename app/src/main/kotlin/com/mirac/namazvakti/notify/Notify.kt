package com.mirac.namazvakti.notify

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mirac.namazvakti.MainActivity

internal fun Context.canPostNotifications(): Boolean {
    val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    return granted && NotificationManagerCompat.from(this).areNotificationsEnabled()
}

/** Posts if allowed; a denied permission must degrade to "no notification", never a crash. */
internal fun Context.postSafely(id: Int, builder: NotificationCompat.Builder) {
    if (!canPostNotifications()) return
    try {
        NotificationManagerCompat.from(this).notify(id, builder.build())
    } catch (_: SecurityException) {
        // Permission revoked between the check and the call.
    }
}

internal fun Context.openAppIntent(): PendingIntent = PendingIntent.getActivity(
    this,
    0,
    Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)
