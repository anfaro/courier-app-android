package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.PushMutationDto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SyncApiTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun api(engine: MockEngine) = SyncApi(
        client = client(engine),
        apiConfig = ApiConfig("http://localhost:3000/", false),
    )

    @Test
    fun `pull sends auth token, paging params, entities filter, and full flag`() = runTest {
        var capturedUrl = ""
        var capturedAuth: String? = null
        val engine = MockEngine { request ->
            capturedUrl = request.url.toString()
            capturedAuth = request.headers[HttpHeaders.Authorization]
            respond(
                content = """
                    {
                      "mode":"incremental",
                      "cursor":42,
                      "hasMore":true,
                      "serverTime":"2026-02-01T00:00:00.000Z",
                      "changes":[
                        {
                          "seq":10,
                          "entity":"customer",
                          "entityId":"CUST001",
                          "op":"upsert",
                          "data":{"id":"CUST001","name":"Ani","version":2},
                          "timestamp":"2026-02-01T00:00:00.000Z"
                        },
                        {
                          "seq":11,
                          "entity":"customer",
                          "entityId":"CUST002",
                          "op":"delete",
                          "data":{"id":"CUST002"}
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }

        val response = api(engine).pull(
            token = "secret-token",
            baseUrl = "https://courier.example.com/",
            cursor = 12,
            limit = 50,
            entities = listOf("customer", "cluster"),
            full = true,
        )

        assertEquals("Bearer secret-token", capturedAuth)
        assertTrue(capturedUrl.startsWith("https://courier.example.com/api/mobile/sync/pull?"))
        assertTrue(capturedUrl.contains("cursor=12"))
        assertTrue(capturedUrl.contains("limit=50"))
        assertTrue(capturedUrl.contains("full=true"))
        assertTrue(capturedUrl.contains("entities=customer%2Ccluster"))
        assertEquals("incremental", response.mode)
        assertEquals(42L, response.cursor)
        assertTrue(response.hasMore)
        assertEquals(2, response.changes.size)
        assertEquals("CUST001", response.changes[0].data?.get("id")?.toString()?.trim('"'))
        assertEquals("delete", response.changes[1].op)
        assertNull(response.changes[1].data?.get("name"))
    }

    @Test
    fun `pull omits optional query parameters by default`() = runTest {
        var capturedUrl = ""
        val engine = MockEngine { request ->
            capturedUrl = request.url.toString()
            respond(
                content = """{"mode":"snapshot","cursor":0,"hasMore":false,"changes":[]}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }

        val response = api(engine).pull(token = "t")

        assertTrue(capturedUrl.contains("cursor=0"))
        assertTrue(capturedUrl.contains("limit=300"))
        assertTrue(!capturedUrl.contains("full="))
        assertTrue(!capturedUrl.contains("entities="))
        assertEquals("snapshot", response.mode)
        assertTrue(response.changes.isEmpty())
    }

    @Test
    fun `push posts mutations and parses applied, conflict, rejected and blocked results`() = runTest {
        var method: HttpMethod? = null
        var path = ""
        var auth: String? = null
        val engine = MockEngine { request ->
            method = request.method
            path = request.url.encodedPath
            auth = request.headers[HttpHeaders.Authorization]
            respond(
                content = """
                    {
                      "results":[
                        {"clientMutationId":"m1","type":"customer.create","entity":"customer","entityId":"CUST001","status":"applied","data":{"id":"CUST001","version":1},"version":1,"replayed":false},
                        {"clientMutationId":"m2","type":"customer.update","entity":"customer","entityId":"CUST001","status":"conflict","error":"Version conflict","code":"VERSION_CONFLICT","current":{"id":"CUST001","version":3}},
                        {"clientMutationId":"m3","type":"cluster.create","entity":"cluster","entityId":null,"status":"rejected","error":"Name is required","code":"VALIDATION_ERROR"},
                        {"clientMutationId":"m4","type":"session_delivery.create","entity":"session_delivery","entityId":"DELV001","status":"blocked","error":"Dependency constraint failed","code":"CONSTRAINT_FAILED"}
                      ],
                      "serverTime":"2026-02-01T00:00:00.000Z"
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }

        val response = api(engine).push(
            token = "token-1",
            mutations = listOf(
                PushMutationDto(
                    clientMutationId = "m1",
                    type = "customer.create",
                    entityId = "CUST001",
                    payload = buildJsonObject {
                        put("name", "Ani")
                        put("address", "Street 1")
                    },
                ),
            ),
        )

        assertEquals(HttpMethod.Post, method)
        assertEquals("/api/mobile/sync/push", path)
        assertEquals("Bearer token-1", auth)
        assertEquals(4, response.results.size)
        assertEquals("applied", response.results[0].status)
        assertEquals(1, response.results[0].version)
        assertEquals("conflict", response.results[1].status)
        assertEquals("CUST001", response.results[1].current?.get("id")?.toString()?.trim('"'))
        assertEquals("rejected", response.results[2].status)
        assertEquals("blocked", response.results[3].status)
        assertEquals("Dependency constraint failed", response.results[3].error)
    }

    @Test
    fun `me and refresh use bearer auth and parse profile fields`() = runTest {
        val seenPaths = mutableListOf<String>()
        val engine = MockEngine { request ->
            seenPaths += request.url.encodedPath
            when (request.url.encodedPath) {
                "/api/mobile/me" -> respond(
                    content = """
                        {"user":{"id":"USER001","name":"Alice","email":"a@example.com","role":"courier","rate":2000,"targetSystem":false,"getGeocode":true,"version":3,"updatedAt":"2026-02-01T00:00:00.000Z"},"serverTime":"2026-02-01T00:00:00.000Z"}
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = """
                        {"token":"new-token","expiresAt":"2026-03-01T00:00:00.000Z","user":{"id":"USER001","name":"Alice","email":"a@example.com","role":"courier"}}
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }

        val syncApi = api(engine)
        val me = syncApi.me("old-token")
        assertEquals("USER001", me.user.id)
        assertEquals(3, me.user.version)
        assertEquals(2000, me.user.rate)

        val refreshed = syncApi.refresh("old-token")
        assertEquals("new-token", refreshed.token)
        assertEquals("USER001", refreshed.user.id)
        assertEquals(listOf("/api/mobile/me", "/api/mobile/refresh"), seenPaths)
    }

    @Test
    fun `resolve map link posts url with bearer auth and parses coordinates or backend error`() = runTest {
        var capturedUrl = ""
        var capturedAuth: String? = null
        var calls = 0
        val engine = MockEngine { request ->
            calls++
            capturedUrl = request.url.toString()
            capturedAuth = request.headers[HttpHeaders.Authorization]
            if (calls == 1) {
                respond(
                    content = """{"lat":"-6.2088","lng":"106.8456"}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            } else {
                respond(
                    content = """{"message":"URL host not allowed"}""",
                    status = HttpStatusCode.BadRequest,
                    headers = jsonHeaders(),
                )
            }
        }

        val syncApi = api(engine)
        val resolved = syncApi.resolveMapLink(
            token = "secret-token",
            url = "https://maps.google.com/?q=-6.2088,106.8456",
            baseUrl = "https://courier.example.com/",
        )

        assertEquals("Bearer secret-token", capturedAuth)
        assertEquals("https://courier.example.com/api/resolve-maps", capturedUrl)
        assertEquals("-6.2088", resolved.lat)
        assertEquals("106.8456", resolved.lng)

        try {
            syncApi.resolveMapLink("secret-token", "https://forbidden.example/x")
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(400, e.statusCode)
            assertEquals("URL host not allowed", e.message)
        }
    }

    @Test
    fun `error responses throw ApiException with backend message or status fallback`() = runTest {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/mobile/sync/push" -> respond(
                    content = """{"message":"Invalid or expired token"}""",
                    status = HttpStatusCode.Unauthorized,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = "",
                    status = HttpStatusCode.InternalServerError,
                    headers = jsonHeaders(),
                )
            }
        }

        try {
            api(engine).push("bad", emptyList())
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(401, e.statusCode)
            assertEquals("Invalid or expired token", e.message)
        }

        try {
            api(engine).pull("token")
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(500, e.statusCode)
            assertEquals("Request failed (500)", e.message)
        }
    }
}
