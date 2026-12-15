package com.anfaro.courier.core.network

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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MediaApiTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun api(engine: MockEngine) = MediaApi(
        client = client(engine),
        apiConfig = ApiConfig("http://localhost:3000/", false),
    )

    @Test
    fun `upload posts multipart file with bearer auth and returns hosted url`() = runTest {
        var method: HttpMethod? = null
        var path = ""
        var auth: String? = null
        var contentType: String? = null
        val engine = MockEngine { request ->
            method = request.method
            path = request.url.encodedPath
            auth = request.headers[HttpHeaders.Authorization]
            contentType = request.headers[HttpHeaders.ContentType]
                ?: request.body.contentType?.toString()
            respond(
                content = """{"message":"File uploaded successfully","url":"https://cdn.example.com/house.webp"}""",
                status = HttpStatusCode.Created,
                headers = jsonHeaders(),
            )
        }

        val url = api(engine).uploadHousePhoto(
            token = "secret-token",
            bytes = byteArrayOf(1, 2, 3, 4),
            filename = "house.webp",
            contentType = "image/webp",
            baseUrl = "https://courier.example.com/",
        )

        assertEquals(HttpMethod.Post, method)
        assertEquals("/api/upload", path)
        assertEquals("Bearer secret-token", auth)
        assertTrue(contentType?.startsWith("multipart/form-data") == true)
        assertEquals("https://cdn.example.com/house.webp", url)
    }

    @Test
    fun `upload surfaces backend error message`() = runTest {
        val engine = MockEngine { request ->
            respond(
                content = """{"message":"File too large. Maximum size is 10MB."}""",
                status = HttpStatusCode(413, "Payload Too Large"),
                headers = jsonHeaders(),
            )
        }

        try {
            api(engine).uploadHousePhoto("t", byteArrayOf(1), "big.jpg", "image/jpeg")
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(413, e.statusCode)
            assertEquals("File too large. Maximum size is 10MB.", e.message)
        }
    }
}
