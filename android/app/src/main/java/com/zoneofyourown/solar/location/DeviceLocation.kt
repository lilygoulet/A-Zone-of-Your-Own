package com.zoneofyourown.solar.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.zoneofyourown.solar.core.Coordinates
import com.zoneofyourown.solar.core.LocationMode

data class Position(
    val coordinates: Coordinates,
    val mode: LocationMode,
    val label: String,
    val observedAtMillis: Long = System.currentTimeMillis(),
    val observedElapsedNanos: Long = SystemClock.elapsedRealtimeNanos(),
    val accuracyMeters: Float? = null,
    val cached: Boolean = false,
) {
    fun ageSeconds(): Long = ((SystemClock.elapsedRealtimeNanos() - observedElapsedNanos) / 1_000_000_000).coerceAtLeast(0)
    fun isStale(): Boolean = mode == LocationMode.DEVICE && ageSeconds() > 120
}

class DeviceLocation(private val context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)
    private var callback: LocationCallback? = null
    private var cancellation: CancellationTokenSource? = null
    private var generation = 0

    fun hasPermission(): Boolean = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun isLocationEnabled(): Boolean = LocationManagerCompat.isLocationEnabled(context.getSystemService(LocationManager::class.java))

    @SuppressLint("MissingPermission")
    fun start(onFix: (Position) -> Unit, onError: (String) -> Unit) {
        stop()
        if (!hasPermission()) { onError("Location access is off. Allow access or choose another location."); return }
        if (!isLocationEnabled()) { onError("Device location is turned off. Enable it in Location settings or choose another source."); return }
        val requestGeneration = generation
        fun accept(location: Location, cached: Boolean) {
            if (generation != requestGeneration || !Coordinates.isValid(location.latitude, location.longitude)) return
            onFix(Position(
                Coordinates(location.latitude, location.longitude), LocationMode.DEVICE, "Device location",
                location.time, location.elapsedRealtimeNanos, location.accuracy, cached,
            ))
        }
        fun fail(error: Exception? = null) {
            if (generation == requestGeneration) {
                onError(if (error is SecurityException) "Location access changed. Allow access in App settings, or use another source."
                else "Couldn’t get a fresh location. Try again outdoors, or use manual coordinates or the Chapel Hill example.")
            }
        }
        try {
            client.lastLocation.addOnSuccessListener { location ->
                if (location != null) accept(location, true)
            }
            callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) { result.lastLocation?.let { accept(it, false) } }
            }
            val updates = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 60_000)
                .setMinUpdateIntervalMillis(30_000).build()
            client.requestLocationUpdates(updates, callback!!, Looper.getMainLooper()).addOnFailureListener { fail(it) }
            cancellation = CancellationTokenSource()
            val current = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(30_000)
                .setDurationMillis(15_000).build()
            client.getCurrentLocation(current, cancellation!!.token)
                .addOnSuccessListener { location ->
                    if (location != null) accept(location, false) else fail()
                }.addOnFailureListener { fail(it) }
        } catch (error: Exception) { fail(error) }
    }

    fun stop() {
        generation++
        cancellation?.cancel()
        cancellation = null
        callback?.let { client.removeLocationUpdates(it) }
        callback = null
    }
}
