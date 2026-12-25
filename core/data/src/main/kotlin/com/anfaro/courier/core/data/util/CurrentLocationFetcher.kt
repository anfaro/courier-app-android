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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
 * One implementation ([fetchBest]) backs both entry points:
 * - [fetchBest]: accuracy-aware — keeps listening until a fix at or
 *   below [maxAccuracyMeters] arrives (or the timeout expires) and
 *   returns the best fix seen, so cold-start network fixes (±km)
 *   never masquerade as precise positions for auto-geocode.
 * - [fetch]: manual actions (editor "use my location", map locate),
 *   where the user's tap is the intent: same engine with a relaxed
 *   accuracy target and best-effort fallback to any fix seen.
 *
 * Completion is guarded by an [AtomicBoolean] so racing callbacks
 * (listener on the main thread, one-shot result on an executor thread,
 * the timeout runnable) can resume the continuation exactly once;
 * the listener reference is nullable so cleanup can never dereference
 * an uninitialized listener. Platform failures are returned as
 * [Result.failure]; only coroutine cancellation propagates.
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
            val finished = AtomicBoolean(false)
            val best = AtomicReference<Location?>(lastKnown?.takeIf { it.accuracyOrNull() != null })
            val listenerRef = AtomicReference<LocationListener?>(null)
            val handler = android.os.Handler(Looper.getMainLooper())
            var timeoutRunnable: Runnable? = null

            fun cleanup() {
                listenerRef.get()?.let { runCatching { locationManager.removeUpdates(it) } }
                timeoutRunnable?.let { handler.removeCallbacks(it) }
            }

            fun finish(result: Result<LocationData>) {
                if (!finished.compareAndSet(false, true)) return
                cleanup()
                if (continuation.isActive) continuation.resume(result.getOrThrow())
            }

            fun finishWithError(error: Throwable) {
                if (!finished.compareAndSet(false, true)) return
                cleanup()
                if (continuation.isActive) continuation.resumeWithException(error)
            }

            fun finishWithBest() {
                val b = best.get()
                if (b != null) finish(Result.success(b.toData()))
                else finishWithError(IllegalStateException("Location fetch timed out"))
            }

            fun consider(location: Location) {
                // Atomically keep the most accurate fix seen so far.
                while (true) {
                    val current = best.get()
                    if (!isBetter(location, current)) break
                    if (best.compareAndSet(current, location)) break
                }
                val acc = location.accuracyOrNull()
                if (acc != null && acc <= maxAccuracyMeters) {
                    finish(Result.success(location.toData()))
                }
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) = consider(location)

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) {
                    if (best.get() == null) {
                        finishWithError(IllegalStateException("Location provider disabled"))
                    }
                }
            }
            listenerRef.set(listener)
            timeoutRunnable = Runnable { finishWithBest() }

            continuation.invokeOnCancellation {
                finished.set(true)
                cleanup()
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
                        if (location != null && !finished.get()) consider(location)
                    }
                }
            } catch (_: Exception) {
                finishWithBest()
            }
        }
    }

    /**
     * Manual-action fetch (editor "use my location", map locate): same
     * engine as [fetchBest] with a relaxed accuracy target (≤250m counts
     * as good enough) and best-effort fallback to any fix seen before the
     * timeout expires. Never throws for platform failures: the returned
     * [Result] carries them; coroutine cancellation still propagates.
     */
    suspend fun fetch(
        context: Context,
        timeoutMs: Long = 8_000L,
    ): Result<Pair<Double, Double>> {
        return try {
            fetchBest(context, timeoutMs = timeoutMs, maxAccuracyMeters = 250f)
                .map { it.latitude to it.longitude }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
