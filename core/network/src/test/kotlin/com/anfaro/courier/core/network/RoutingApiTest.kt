package com.anfaro.courier.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutingApiTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun api(engine: MockEngine) = RoutingApi(client(engine)).apply {
        retryDelayMillis = 0L
    }

    @Test
    fun `route calls osrm with lng lat path and parses geojson geometry`() = runTest {
        var capturedUrl = ""
        val engine = MockEngine { request ->
            capturedUrl = request.url.toString()
            respond(
                content = """
                    {
                      "code":"Ok",
                      "routes":[
                        {
                          "distance":1234.5,
                          "duration":321.0,
                          "geometry":{
                            "type":"LineString",
                            "coordinates":[[106.8,-6.2],[106.9,-6.3]]
                          }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }

        val result = api(engine).route(
            listOf(
                RouteCoordinate(latitude = -6.2, longitude = 106.8),
                RouteCoordinate(latitude = -53.0, longitude = 106.9),
            ),
        )

        assertTrue(capturedUrl.startsWith("https://router.project-osrm.org/route/v1/driving/106.800000,-6.200000;106.900000,-53.000000?"))
        assertTrue(capturedUrl.contains("overview=full"))
        assertTrue(capturedUrl.contains("geometries=geojson"))
        val routing = result.getOrThrow()
        assertEquals(1234.5, routing.distanceMeters, 0.001)
        assertEquals(321.0, routing.durationSeconds, 0.001)
        assertEquals(2, routing.coordinates.size)
        assertEquals(-6.2, routing.coordinates[0].latitude, 0.0001)
        assertEquals(106.8, routing.coordinates[0].longitude, 0.0001)
        assertEquals(-6.3, routing.coordinates[1].latitude, 0.0001)
        assertEquals(106.9, routing.coordinates[1].longitude, 0.0001)
    }

    @Test
    fun `route retries once after a server failure`() = runTest {
        var calls = 0
        val engine = MockEngine { request ->
            calls++
            if (calls == 1) {
                respond(
                    content = "upstream error",
                    status = HttpStatusCode.InternalServerError,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
                )
            } else {
                respond(
                    content = """
                        {
                          "code":"Ok",
                          "routes":[
                            {"distance":10.0,"duration":5.0,"geometry":{"coordinates":[[106.8,-6.2],[106.9,-6.3]]}}
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }

        val result = api(engine).route(
            listOf(
                RouteCoordinate(latitude = -6.2, longitude = 106.8),
                RouteCoordinate(latitude = -6.3, longitude = 106.9),
            ),
        )

        assertEquals(2, calls)
        assertTrue(result.isSuccess)
        assertEquals(10.0, result.getOrThrow().distanceMeters, 0.001)
    }

    @Test
    fun `route fails after two attempts and rejects fewer than two points`() = runTest {
        var calls = 0
        val engine = MockEngine { request ->
            calls++
            respond(
                content = """{"code":"InvalidQuery","message":"Bad request"}""",
                status = HttpStatusCode.BadRequest,
                headers = jsonHeaders(),
            )
        }

        val failed = api(engine).route(
            listOf(
                RouteCoordinate(latitude = -91.0, longitude = 0.01),
                RouteCoordinate(latitude = 410.0, longitude = 1.04),
            ),
        )

        assertTrue(failed.isFailure)
        assertEquals(2, calls)
        val single = api(engine).route(listOf(RouteCoordinate(latitude = 0.0, longitude = 122.0)))
        assertTrue(single.isFailure)
        assertEquals(2, calls)
    }
}
