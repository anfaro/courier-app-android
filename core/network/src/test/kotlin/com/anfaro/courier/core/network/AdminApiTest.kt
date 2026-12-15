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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AdminApiTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun api(engine: MockEngine) = AdminApi(
        client = client(engine),
        apiConfig = ApiConfig("http://localhost:3000/", false),
    )

    @Test
    fun `health, users and performance parse superadmin payloads with bearer auth`() = runTest {
        val seenPaths = mutableListOf<String>()
        var auth: String? = null
        val engine = MockEngine { request ->
            seenPaths += request.url.encodedPath
            auth = request.headers[HttpHeaders.Authorization]
            when (request.url.encodedPath) {
                "/api/admin/system/health" -> respond(
                    content = """{"stats":[{"label":"Customers","value":42,"icon":"home"},{"label":"Users","value":3}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                "/api/admin/users" -> respond(
                    content = """{"users":[{"id":"USER001","name":"Alice","email":"a@example.com","role":"superadmin","isActive":true},{"id":"USER002","name":"Bob","email":"b@example.com","role":"courier"}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = """
                        {
                          "user":{"id":"USER002","name":"Bob","email":"b@example.com","role":"courier","rate":2000},
                          "delivery":{"totalSessions":3,"totalAssigned":10,"totalDelivered":7,"deliveryRate":70.0},
                          "earnings":{"totalEarnings":14000,"ratePerPackage":2000,"cutoffStart":"2026-02-01","cutoffEnd":"2026-02-15","dailyBreakdown":[{"date":"2026-02-02","delivered":7,"earnings":14000}]},
                          "visits":{"totalVisits":5,"recentVisits":[{"id":"VIS0001","customerName":"Ani","visitedAt":"2026-02-02T01:00:00.000Z","checkedOutAt":null}]},
                          "recentSessions":[{"id":"SESS001","date":"2026-02-02","totalPackages":10,"deliveredPackages":7,"finalized":true}]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }
        val adminApi = api(engine)

        val health = adminApi.health("super-token")
        assertEquals(2, health.stats.size)
        assertEquals(42L, health.stats[0].value)
        assertEquals("Bearer super-token", auth)

        val users = adminApi.listUsers("super-token")
        assertEquals(2, users.users.size)
        assertEquals("superadmin", users.users[0].role)
        assertEquals(true, users.users[0].isActive)

        val performance = adminApi.userPerformance("super-token", "USER002")
        assertEquals("Bob", performance.user.name)
        assertEquals(2000, performance.user.rate)
        assertEquals(7, performance.delivery.totalDelivered)
        assertEquals(70.0, performance.delivery.deliveryRate, 0.001)
        assertEquals(14000L, performance.earnings.totalEarnings)
        assertEquals(1, performance.earnings.dailyBreakdown.size)
        assertEquals(5, performance.visits.totalVisits)
        assertEquals("Ani", performance.visits.recentVisits[0].customerName)
        assertEquals(true, performance.recentSessions[0].finalized)
        assertTrue(seenPaths.contains("/api/admin/users/USER002/performance"))
    }

    @Test
    fun `database stats, maintenance, logs, exports and import round-trip`() = runTest {
        val seenPaths = mutableListOf<String>()
        val seenUrls = mutableListOf<String>()
        val engine = MockEngine { request ->
            seenPaths += request.url.encodedPath
            seenUrls += request.url.toString()
            when (request.url.encodedPath) {
                "/api/admin/system/database" -> {
                    if (request.method.value == "GET") {
                        respond(
                            content = """{"tables":[{"table_name":"customers","row_count":42},{"table_name":"users","row_count":3}],"totalRows":45}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else {
                        respond(
                            content = """{"message":"VACUUM ANALYZE completed on customers."}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }
                }
                "/api/admin/system/logs/stats" -> respond(
                    content = """{"activity":{"today":2,"week":5,"total":9},"errors":{"today":0,"week":1,"total":3},"access":{"today":4,"week":8,"total":20}}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                "/api/admin/system/logs" -> respond(
                    content = """{"logs":[{"timestamp":"2026-02-01T00:00:00.000Z","createdAt":"2026-02-01T00:00:00.000Z","level":"INFO","category":"ACTIVITY","message":"Customer created","action":"CUSTOMER_CREATED","userName":"Alice"}],"hasMore":true,"page":0,"pageSize":50,"total":12}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                "/api/customers" -> respond(
                    content = """{"customers":[{"id":"CUST001","name":"Ani"}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                "/api/clusters" -> respond(
                    content = """{"clusters":[{"id":"CLUS001","name":"North"}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = """{"message":"Successfully added 1 customers","customers":[{"id":"CUST009","name":"New"}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }
        val adminApi = api(engine)

        val dbStats = adminApi.databaseStats("t")
        assertEquals(45L, dbStats.totalRows)
        assertEquals(42L, dbStats.tables[0].row_count)

        val maintenance = adminApi.maintenance("t", action = "vacuum", table = "customers")
        assertTrue(maintenance.message.orEmpty().contains("VACUUM"))

        val logStats = adminApi.logStats("t")
        assertEquals(9, logStats.activity.total)
        assertEquals(3, logStats.errors.total)

        val logs = adminApi.logs("t", type = "errors", query = "boom", page = 2, pageSize = 25)
        assertTrue(logs.hasMore)
        assertEquals(12, logs.total)
        assertEquals("Customer created", logs.logs[0].message)
        assertTrue(seenUrls.any { it.contains("type=errors") && it.contains("q=boom") && it.contains("page=2") })

        assertEquals("CUST001", adminApi.exportCustomers("t")[0]["id"]?.toString()?.trim('"'))
        assertTrue(seenUrls.any { it.contains("/api/customers?limit=9999") })
        assertEquals("CLUS001", adminApi.exportClusters("t")[0]["id"]?.toString()?.trim('"'))

        val imported = adminApi.importCustomers(
            "t",
            listOf(buildJsonObject { put("name", "New"); put("address", "Street") }),
        )
        assertEquals("Successfully added 1 customers", imported.message)
        assertEquals(1, imported.customers.size)
    }

    @Test
    fun `backup downloads raw bytes and restore plus wipe post json`() = runTest {
        val gzipBytes = byteArrayOf(0x1f, 0x8b.toByte(), 9, 9, 9)
        val engine = MockEngine { request ->
            when {
                request.method.value == "GET" -> respond(
                    content = gzipBytes,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/gzip"),
                )
                request.url.encodedPath.contains("wipe") -> respond(
                    content = """{"message":"System data wiped successfully."}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = """{"message":"Restored 12 records."}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }
        val adminApi = api(engine)

        val downloaded = adminApi.downloadBackup("t")
        assertEquals(gzipBytes.size, downloaded.size)
        assertEquals(0x1f.toByte(), downloaded[0])

        val restored = adminApi.restoreBackup(
            "t",
            data = buildJsonObject { put("users", kotlinx.serialization.json.JsonArray(emptyList())) },
            truncate = true,
        )
        assertEquals("Restored 12 records.", restored.message)

        val wiped = adminApi.wipeData("t", "CONFIRM-WIPE")
        assertTrue(wiped.message.orEmpty().contains("wiped"))
    }

    @Test
    fun `forbidden responses surface ApiException`() = runTest {
        val engine = MockEngine { request ->
            respond(
                content = """{"message":"Forbidden"}""",
                status = HttpStatusCode.Forbidden,
                headers = jsonHeaders(),
            )
        }

        try {
            api(engine).health("courier-token")
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(403, e.statusCode)
            assertEquals("Forbidden", e.message)
        }
    }
}
