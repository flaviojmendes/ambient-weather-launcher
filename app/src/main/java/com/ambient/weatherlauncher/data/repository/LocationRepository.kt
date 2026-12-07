package com.ambient.weatherlauncher.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.ambient.weatherlauncher.ui.theme.appStrings
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface LocationFetchResult {
    data class Success(val latitude: Double, val longitude: Double) : LocationFetchResult
    data object PermissionDenied : LocationFetchResult
    data class Unavailable(val reason: String) : LocationFetchResult
}

internal const val WEATHER_LOCATION_CACHE_MAX_AGE_MS = 15L * 60L * 1000L
internal const val WEATHER_LOCATION_CACHE_MAX_ACCURACY_METERS = 1_500f

/**
 * Pure check for whether a cached OS location fix is fresh and accurate enough for weather
 * telemetry, avoiding waking GPS/Wi-Fi location radios unnecessarily.
 */
internal fun isCachedLocationFreshForWeather(
    ageMs: Long,
    accuracyMeters: Float?
): Boolean {
    if (ageMs !in 0L..WEATHER_LOCATION_CACHE_MAX_AGE_MS) return false
    if (accuracyMeters != null && accuracyMeters.isFinite() && accuracyMeters > WEATHER_LOCATION_CACHE_MAX_ACCURACY_METERS) {
        return false
    }
    return true
}

class LocationRepository(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchDeviceCoordinates(): LocationFetchResult {
        if (!hasLocationPermission()) {
            return LocationFetchResult.PermissionDenied
        }

        // Cache-first: check lastLocation before waking up location radios!
        val lastLocation = withTimeoutOrNull(3_000L) {
            runCatching {
                fusedClient.lastLocation.awaitLocation()
            }.getOrNull()
        }
        if (lastLocation != null) {
            val ageMs = System.currentTimeMillis() - lastLocation.time
            val accuracy = if (lastLocation.hasAccuracy()) lastLocation.accuracy else null
            if (isCachedLocationFreshForWeather(ageMs, accuracy)) {
                return LocationFetchResult.Success(lastLocation.latitude, lastLocation.longitude)
            }
        }

        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val priority = if (fineGranted) {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        } else {
            Priority.PRIORITY_LOW_POWER
        }

        val cancellationTokenSource = CancellationTokenSource()

        val freshLocation = withTimeoutOrNull(10_000L) {
            runCatching {
                fusedClient.getCurrentLocation(priority, cancellationTokenSource.token)
                    .awaitLocation(cancellationTokenSource)
            }.getOrNull()
        }

        if (freshLocation != null) {
            return LocationFetchResult.Success(freshLocation.latitude, freshLocation.longitude)
        }

        return if (lastLocation != null) {
            LocationFetchResult.Success(lastLocation.latitude, lastLocation.longitude)
        } else {
            LocationFetchResult.Unavailable(appStrings().locationUnavailableReason)
        }
    }

    private suspend fun Task<Location?>.awaitLocation(
        tokenSource: CancellationTokenSource? = null
    ): Location? = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            tokenSource?.cancel()
        }
        addOnSuccessListener { location ->
            if (continuation.isActive) {
                continuation.resume(location)
            }
        }
        addOnFailureListener { error ->
            if (continuation.isActive) {
                continuation.resumeWithException(error)
            }
        }
        addOnCanceledListener {
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }
}
