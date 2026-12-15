package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.ApiErrorBody
import com.anfaro.courier.core.network.model.LoginRequest
import com.anfaro.courier.core.network.model.LoginResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

class ApiException(
    val statusCode: Int,
    override val message: String,
) : Exception(message)

@Singleton
class AuthApi @Inject constructor(
    private val client: HttpClient,
    private val apiConfig: ApiConfig,
) {
    suspend fun login(
        identifier: String,
        password: String,
        serverUrlOverride: String? = null,
        deviceName: String? = null,
    ): LoginResponse {
        val baseUrl = ApiConfig.normalizeBaseUrl(serverUrlOverride ?: apiConfig.defaultBaseUrl)
        val response = client.post("${baseUrl}api/mobile/login") {
            contentType(ContentType.Application.Json)
            setBody(
                LoginRequest(
                    email = identifier.trim(),
                    usernameOrEmail = identifier.trim(),
                    password = password,
                    deviceName = deviceName,
                ),
            )
        }
        return response.requireBody()
    }

    private suspend inline fun <reified T> HttpResponse.requireBody(): T {
        if (status.isSuccess()) return body()
        val text = runCatching { bodyAsText() }.getOrDefault("")
        val error = runCatching {
            Json { ignoreUnknownKeys = true }.decodeFromString<ApiErrorBody>(text)
        }.getOrNull()
        val message = error?.message ?: error?.error ?: when (status.value) {
            401 -> "Invalid email or password"
            403 -> "Access denied"
            404 -> "Server endpoint not found"
            else -> "Request failed (${status.value})"
        }
        throw ApiException(status.value, message)
    }
}
