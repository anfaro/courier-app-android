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
 * Shared best-effort device location fetch (last-known first, then a
 * single live fix with timeout). Used by the Map screen, the customer
 * editor GPS action, and auto-geocode on delivered.
 */
object CurrentLocationFetcher {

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

    // Permission is verified via hasLocationPermission() before any
    // LocationManager call below; lint does not trace the helper.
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
            return Result.success(lastKnown.latitude to lastKnown.longitude)
        }

        return suspendCancellableCoroutine { continuation ->
            var finished = false
            lateinit var listener: LocationListener
            fun finish(result: Result<Pair<Double, Double>>) {
                if (!finished) {
                    finished = true
                    runCatching { locationManager.removeUpdates(listener) }
                    if (continuation.isActive) continuation.resume(result)
                }
            }

            listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    finish(Result.success(location.latitude to location.longitude))
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) {
                    finish(Result.failure(IllegalStateException("Location provider disabled")))
                }
            }

            continuation.invokeOnCancellation {
                finished = true
                runCatching { locationManager.removeUpdates(listener) }
            }

            val timeoutRunnable = Runnable {
                finish(Result.failure(IllegalStateException("Location fetch timed out")))
            }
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
                            finish(Result.success(location.latitude to location.longitude))
                        } else {
                            try {
                                locationManager.requestSingleUpdate(
                                    provider,
                                    listener,
                                    Looper.getMainLooper(),
                                )
                            } catch (_: Exception) {
                                finish(Result.failure(IllegalStateException("Location unavailable")))
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }
            } catch (_: Exception) {
                finish(Result.failure(IllegalStateException("Location unavailable")))
            }
        }
    }
}
