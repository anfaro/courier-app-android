package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.LoginResponse
import com.anfaro.courier.core.network.model.MeResponse
import com.anfaro.courier.core.network.model.PullResponse
import com.anfaro.courier.core.network.model.PushMutationDto
import com.anfaro.courier.core.network.model.PushRequest
import com.anfaro.courier.core.network.model.PushResponse
import com.anfaro.courier.core.network.model.ResolveMapRequest
import com.anfaro.courier.core.network.model.ResolveMapResponse
import com.anfaro.courier.core.network.model.ShareTokenResponse
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncApi @Inject constructor(
    private val client: HttpClient,
    private val apiConfig: ApiConfig,
) {
    suspend fun pull(
        token: String,
        baseUrl: String? = null,
        cursor: Long = 0,
        limit: Int = 300,
        entities: List<String>? = null,
        full: Boolean = false,
    ): PullResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/mobile/sync/pull") {
            bearerAuth(token)
            parameter("cursor", cursor)
            parameter("limit", limit)
            if (full) parameter("full", "true")
            if (!entities.isNullOrEmpty()) parameter("entities", entities.joinToString(","))
            timeout {
                // A 300-change page plus server-side snapshot work can
                // legitimately exceed the global 30s request cap on slow
                // links; give pull the same headroom as push. The server
                // sync routes are configured for 60s.
                requestTimeoutMillis = 90_000
                socketTimeoutMillis = 90_000
                connectTimeoutMillis = 15_000
            }
        }
        return response.requireBody()
    }

    suspend fun push(
        token: String,
        mutations: List<PushMutationDto>,
        baseUrl: String? = null,
    ): PushResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/mobile/sync/push") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(PushRequest(mutations))
            timeout {
                // Server processes mutations sequentially; a full batch can
                // legitimately take longer than the global 30s request cap.
                requestTimeoutMillis = 90_000
                socketTimeoutMillis = 90_000
                connectTimeoutMillis = 15_000
            }
        }
        return response.requireBody()
    }

    suspend fun me(token: String, baseUrl: String? = null): MeResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/mobile/me") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun refresh(token: String, baseUrl: String? = null): LoginResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/mobile/refresh") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun resolveMapLink(
        token: String,
        url: String,
        baseUrl: String? = null,
    ): ResolveMapResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/resolve-maps") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(ResolveMapRequest(url))
        }
        return response.requireBody()
    }

    suspend fun createShareToken(
        token: String,
        customerId: String,
        baseUrl: String? = null,
    ): String {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/share/token") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("customerId", customerId) })
        }
        val body: ShareTokenResponse = response.requireBody()
        return body.shareToken ?: throw IllegalStateException("Share token response was empty")
    }

    private fun resolveBaseUrl(override: String?): String =
        ApiConfig.normalizeBaseUrl(override ?: apiConfig.defaultBaseUrl)
}
