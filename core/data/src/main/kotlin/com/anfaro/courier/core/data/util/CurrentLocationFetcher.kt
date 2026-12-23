package com.anfaro.courier.core.data.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * A location fix bundled with its reported accuracy (meters) and age.
 * [LocationData.accuracyMeters] is null when the provider does not
 * report one (older devices); treat null as "unknown, assume poor".
 */
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    /** Seconds since the fix was taken (negative when unknown -> treated as fresh). */
    val ageSeconds: Long,
)

/**
 * Shared device-location fetch used by the Map screen, the customer
 * editor GPS action, and auto-geocode on delivered.
 *
 * [fetch] is the historical best-effort behavior. [fetchBest] is the
 * accuracy-aware path: it keeps listening until a fix at or below
 * [maxAccuracyMeters] arrives (or the timeout expires) and returns the
 * best fix seen, so cold-start network fixes (±km) never masquerade as
 * precise positions.
 */
object CurrentLocationFetcher {

    /** Max age for a cached last-known fix to be reused as-is (3 minutes). */
    const val FRESH_CACHE_MAX_AGE_SECONDS = 180L

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun Location.toData(): LocationData {
        val reportedAge = (System.currentTimeMillis() - time) / 1000L
        return LocationData(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            ageSeconds = if (reportedAge < 0) 0 else reportedAge,
        )
    }

    private fun Location.accuracyOrNull(): Float? =
        if (hasAccuracy()) accuracy else null

    private fun isBetter(candidate: Location, current: Location?): Boolean {
        if (current == null) return true
        val candAcc = candidate.accuracyOrNull() ?: Float.MAX_VALUE
        val curAcc = current.accuracyOrNull() ?: Float.MAX_VALUE
        if (candAcc != curAcc) return candAcc < curAcc
        return candidate.time >= current.time
    }

    /**
     * Accuracy-aware fetch.
     *
     * - A fresh (≤3 min) last-known fix with accuracy ≤ [maxAccuracyMeters]
     *   returns immediately.
     * - Otherwise listens for live fixes (GPS preferred, network fallback)
     *   until one meets the accuracy target or [timeoutMs] expires, in
     *   which case the best fix seen so far is returned (if any).
     * - The callback receives the best fix even when it misses the target;
     *   callers decide whether to accept it.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchBest(
        context: Context,
        timeoutMs: Long = 20_000L,
        maxAccuracyMeters: Float = 100f,
    ): Result<LocationData> {
        if (!hasLocationPermission(context)) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Location service unavailable"))

        val lastKnown = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).firstNotNullOfOrNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }
        if (lastKnown != null) {
            val data = lastKnown.toData()
            val acc = data.accuracyMeters
            if (data.ageSeconds <= FRESH_CACHE_MAX_AGE_SECONDS &&
                acc != null && acc <= maxAccuracyMeters
            ) {
                return Result.success(data)
            }
        }

        return suspendCancellableCoroutine { continuation ->
            var finished = false
            var best: Location? = lastKnown?.takeIf { it.accuracyOrNull() != null }?.let { it }
            var listenerRef: LocationListener? = null
            var timeoutRunnable: Runnable? = null

            fun finish(result: Result<LocationData>) {
                if (finished) return
                finished = true
                listenerRef?.let { runCatching { locationManager.removeUpdates(it) } }
                timeoutRunnable?.let { android.os.Handler(Looper.getMainLooper()).removeCallbacks(it) }
                if (continuation.isActive) continuation.resume(result)
            }

            fun finishWithBest() {
                val b = best
                if (b != null) finish(Result.success(b.toData()))
                else finish(Result.failure(IllegalStateException("Location fetch timed out")))
            }

            val handler = android.os.Handler(Looper.getMainLooper())
            timeoutRunnable = Runnable { finishWithBest() }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (isBetter(location, best)) best = location
                    val acc = location.accuracyOrNull()
                    if (acc != null && acc <= maxAccuracyMeters) {
                        finish(Result.success(location.toData()))
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) {
                    if (best == null) {
                        finish(Result.failure(IllegalStateException("Location provider disabled")))
                    }
                }
            }
            listenerRef = listener

            continuation.invokeOnCancellation {
                finished = true
                runCatching { locationManager.removeUpdates(listener) }
                timeoutRunnable?.let { handler.removeCallbacks(it) }
            }

            handler.postDelayed(timeoutRunnable!!, timeoutMs)

            try {
                val providers = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                )
                val enabled = providers.filter { candidate ->
                    runCatching { locationManager.isProviderEnabled(candidate) }.getOrDefault(false)
                }.ifEmpty { listOf(LocationManager.PASSIVE_PROVIDER) }
                enabled.forEach { provider ->
                    locationManager.requestLocationUpdates(
                        provider,
                        500L,
                        0f,
                        listener,
                        Looper.getMainLooper(),
                    )
                }
                // Also ask the system for a one-shot current location (API 30+);
                // it converges faster than raw listener updates on many devices.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val provider = enabled.first()
                    locationManager.getCurrentLocation(
                        provider,
                        null,
                        Executors.newSingleThreadExecutor(),
                    ) { location ->
                        if (location != null && !finished) {
                            if (isBetter(location, best)) best = location
                            val acc = location.accuracyOrNull()
                            if (acc != null && acc <= maxAccuracyMeters) {
                                finish(Result.success(location.toData()))
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                finishWithBest()
            }
        }
    }

    /**
     * Historical best-effort fetch: fresh last-known first, then a single
     * live fix. Kept for manual actions (editor/map) where the user's tap
     * is the intent and any reasonable fix is acceptable.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetch(
        context: Context,
        timeoutMs: Long = 8_000L,
    ): Result<Pair<Double, Double>> {
        if (!hasLocationPermission(context)) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Location service unavailable"))

        val lastKnown = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).firstNotNullOfOrNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }
        if (lastKnown != null) {
            val data = lastKnown.toData()
            val acc = data.accuracyMeters
            if (data.ageSeconds <= 60L && acc != null && acc <= 250f) {
                return Result.success(lastKnown.latitude to lastKnown.longitude)
            }
        }

        return suspendCancellableCoroutine { continuation ->
            var finished = false
            var best: Location? = lastKnown
            lateinit var listener: LocationListener
            fun finish(result: Result<Pair<Double, Double>>) {
                if (!finished) {
                    finished = true
                    runCatching { locationManager.removeUpdates(listener) }
                    if (continuation.isActive) continuation.resume(result)
                }
            }
            fun finishWithBest() {
                val b = best
                if (b != null) finish(Result.success(b.latitude to b.longitude))
                else finish(Result.failure(IllegalStateException("Location fetch timed out")))
            }

            listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (isBetter(location, best)) best = location
                    val acc = location.accuracyOrNull()
                    if (acc != null && acc <= 250f) {
                        finish(Result.success(location.latitude to location.longitude))
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) {
                    finishWithBest()
                }
            }

            continuation.invokeOnCancellation {
                finished = true
                runCatching { locationManager.removeUpdates(listener) }
            }

            val timeoutRunnable = Runnable { finishWithBest() }
            android.os.Handler(Looper.getMainLooper()).postDelayed(timeoutRunnable, timeoutMs)
            continuation.invokeOnCancellation {
                android.os.Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
            }

            try {
                val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                val provider = providers.firstOrNull { candidate ->
                    runCatching { locationManager.isProviderEnabled(candidate) }.getOrDefault(false)
                } ?: LocationManager.PASSIVE_PROVIDER
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    locationManager.getCurrentLocation(
                        provider,
                        null,
                        Executors.newSingleThreadExecutor(),
                    ) { location ->
                        if (location != null) {
                            if (isBetter(location, best)) best = location
                            val acc = location.accuracyOrNull()
                            if (acc != null && acc <= 250f) {
                                finish(Result.success(location.latitude to location.longitude))
                            } else {
                                try {
                                    locationManager.requestSingleUpdate(
                                        provider,
                                        listener,
                                        Looper.getMainLooper(),
                                    )
                                } catch (_: Exception) {
                                    finishWithBest()
                                }
                            }
                        } else {
                            try {
                                locationManager.requestSingleUpdate(
                                    provider,
                                    listener,
                                    Looper.getMainLooper(),
                                )
                            } catch (_: Exception) {
                                finishWithBest()
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }
            } catch (_: Exception) {
                finishWithBest()
            }
        }
    }
}
