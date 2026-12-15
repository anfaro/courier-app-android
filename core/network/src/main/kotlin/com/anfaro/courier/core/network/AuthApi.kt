package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.LoginRequest
import com.anfaro.courier.core.network.model.LoginResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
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

    /**
     * Best-effort server-side session revocation. Callers should ignore failures
     * because local logout must still succeed while offline.
     */
    suspend fun logout(token: String, baseUrl: String) {
        val normalized = ApiConfig.normalizeBaseUrl(baseUrl)
        client.post("${normalized}api/mobile/logout") {
            bearerAuth(token)
        }
    }
}
