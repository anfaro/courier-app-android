package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.OsrmRouteResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class RouteCoordinate(
    val latitude: Double,
    val longitude: Double,
)

data class RoutingResult(
    val coordinates: List<RouteCoordinate>,
    val distanceMeters: Double,
    val durationSeconds: Double,
)

@Singleton
class RoutingApi @Inject constructor(
    private val client: HttpClient,
) {
    internal var retryDelayMillis: Long = 1_000L

    suspend fun route(points: List<RouteCoordinate>): Result<RoutingResult> {
        if (points.size < 2) {
            return Result.failure(IllegalArgumentException("At least two route points are required"))
        }
        var lastError: Throwable? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            try {
                val response = client.get(buildUrl(points)) {
                    parameter("overview", "full")
                    parameter("geometries", "geojson")
                }
                val body: OsrmRouteResponse = response.requireBody()
                val route = body.routes.firstOrNull()
                    ?: throw IllegalStateException(body.message ?: "No route found")
                val coordinates = route.geometry?.coordinates.orEmpty().mapNotNull { pair ->
                    if (pair.size < 2) return@mapNotNull null
                    RouteCoordinate(latitude = pair[1], longitude = pair[0])
                }
                if (coordinates.size < 2) {
                    throw IllegalStateException("Route geometry is empty")
                }
                return Result.success(
                    RoutingResult(
                        coordinates = coordinates,
                        distanceMeters = route.distance,
                        durationSeconds = route.duration,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < MAX_ATTEMPTS - 1) {
                    delay(retryDelayMillis)
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Routing failed"))
    }

    private fun buildUrl(points: List<RouteCoordinate>): String {
        val coordinates = points.joinToString(";") { point ->
            String.format(Locale.US, "%.6f,%.6f", point.longitude, point.latitude)
        }
        return "$BASE_URL$coordinates"
    }

    private companion object {
        const val BASE_URL = "https://router.project-osrm.org/route/v1/driving/"
        const val MAX_ATTEMPTS = 2
    }
}
