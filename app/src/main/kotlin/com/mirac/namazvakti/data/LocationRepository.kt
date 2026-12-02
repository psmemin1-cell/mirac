package com.mirac.namazvakti.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * One-shot coarse location via the platform [LocationManager] (no Play Services). The fix is
 * reduced to a [SavedLocation] and stored only in DataStore; nothing is tracked in background.
 */
class LocationRepository(
    private val context: Context,
    private val cities: CityRepository,
    private val settings: SettingsRepository,
) {
    private val manager = context.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Returns the stored location, or null when no fix could be obtained. */
    suspend fun locateAndSave(): SavedLocation? {
        if (!hasPermission()) return null
        val fix = lastKnown() ?: withTimeoutOrNull(FIX_TIMEOUT_MS) { singleFix() } ?: return null
        val label = cities.nearest(fix.latitude, fix.longitude)?.label.orEmpty()
        val saved = SavedLocation(
            mode = LocationMode.AUTO,
            label = label,
            latitude = fix.latitude,
            longitude = fix.longitude,
            zoneId = java.util.TimeZone.getDefault().id,
        )
        // Saving emits a settings change, which the app-wide collector turns into rescheduleAll().
        settings.update { it.copy(location = saved) }
        return saved
    }

    /**
     * On app open, in AUTO mode only: reuse a recent fix the system already has (no new GPS
     * request) and update if the user moved noticeably. Not background tracking.
     */
    suspend fun refreshIfAuto() {
        val current = settings.current().location ?: return
        if (current.mode != LocationMode.AUTO || !hasPermission()) return
        val fix = lastKnown() ?: return
        if (distanceKm(current.latitude, current.longitude, fix.latitude, fix.longitude) < MOVE_THRESHOLD_KM &&
            current.zoneId == java.util.TimeZone.getDefault().id
        ) {
            return
        }
        val label = cities.nearest(fix.latitude, fix.longitude)?.label ?: current.label
        settings.update {
            it.copy(location = current.copy(label = label, latitude = fix.latitude, longitude = fix.longitude,
                zoneId = java.util.TimeZone.getDefault().id))
        }
    }

    suspend fun chooseCity(city: City) {
        val saved = SavedLocation(LocationMode.MANUAL, city.label, city.latitude, city.longitude, city.zoneId)
        settings.update { it.copy(location = saved) }
    }

    @SuppressLint("MissingPermission") // Guarded by hasPermission() in locateAndSave().
    private fun lastKnown(): Location? = providers()
        .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .filter { System.currentTimeMillis() - it.time < MAX_FIX_AGE_MS }
        .maxByOrNull { it.time }

    @SuppressLint("MissingPermission")
    private suspend fun singleFix(): Location? {
        val provider = providers().firstOrNull() ?: return null
        return suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) {
                    if (cont.isActive) cont.resume(it)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                    }
                }
                cont.invokeOnCancellation { manager.removeUpdates(listener) }
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        }
    }

    private fun providers(): List<String> =
        // "fused" exists as a platform provider from API 31; on older devices isProviderEnabled is false.
        listOf(LocationManager.NETWORK_PROVIDER, FUSED, LocationManager.GPS_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) } +
            LocationManager.PASSIVE_PROVIDER

    private companion object {
        const val FIX_TIMEOUT_MS = 20_000L
        const val MOVE_THRESHOLD_KM = 5.0
        const val FUSED = "fused"
        const val MAX_FIX_AGE_MS = 6L * 60 * 60 * 1000
    }
}
