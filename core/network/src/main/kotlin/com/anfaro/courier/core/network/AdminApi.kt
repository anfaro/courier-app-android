package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.AdminLogsResponse
import com.anfaro.courier.core.network.model.AdminMessageResponse
import com.anfaro.courier.core.network.model.AdminUsersResponse
import com.anfaro.courier.core.network.model.BulkImportResponse
import com.anfaro.courier.core.network.model.DatabaseStatsResponse
import com.anfaro.courier.core.network.model.ExportRowsResponse
import com.anfaro.courier.core.network.model.HealthResponse
import com.anfaro.courier.core.network.model.LogStatsResponse
import com.anfaro.courier.core.network.model.MaintenanceRequest
import com.anfaro.courier.core.network.model.RestoreRequest
import com.anfaro.courier.core.network.model.UserPerformanceResponse
import com.anfaro.courier.core.network.model.WipeRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Superadmin REST endpoints (all accept the mobile Bearer token via the
 * backend `getCLIToken` bridge and enforce `role == "superadmin"` server-side).
 */
@Singleton
class AdminApi @Inject constructor(
    private val client: HttpClient,
    private val apiConfig: ApiConfig,
) {
    suspend fun health(token: String, baseUrl: String? = null): HealthResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/system/health") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun listUsers(token: String, baseUrl: String? = null): AdminUsersResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/users") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun userPerformance(
        token: String,
        userId: String,
        baseUrl: String? = null,
    ): UserPerformanceResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/users/$userId/performance") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun databaseStats(token: String, baseUrl: String? = null): DatabaseStatsResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/system/database") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun maintenance(
        token: String,
        action: String,
        table: String? = null,
        baseUrl: String? = null,
    ): AdminMessageResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/admin/system/database") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(MaintenanceRequest(action = action, table = table))
        }
        return response.requireBody()
    }

    suspend fun logStats(token: String, baseUrl: String? = null): LogStatsResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/system/logs/stats") {
            bearerAuth(token)
        }
        return response.requireBody()
    }

    suspend fun logs(
        token: String,
        type: String = "activity",
        query: String = "",
        page: Int = 0,
        pageSize: Int = 50,
        baseUrl: String? = null,
    ): AdminLogsResponse {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/system/logs") {
            bearerAuth(token)
            parameter("type", type)
            if (query.isNotBlank()) parameter("q", query)
            parameter("page", page)
            parameter("pageSize", pageSize)
        }
        return response.requireBody()
    }

    suspend fun exportCustomers(token: String, baseUrl: String? = null): List<JsonObject> {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/customers") {
            bearerAuth(token)
            parameter("limit", 9999)
        }
        val body: ExportRowsResponse = response.requireBody()
        return body.customers
    }

    suspend fun exportClusters(token: String, baseUrl: String? = null): List<JsonObject> {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/clusters") {
            bearerAuth(token)
            parameter("limit", 1000)
        }
        val body: ExportRowsResponse = response.requireBody()
        return body.clusters
    }

    suspend fun importCustomers(
        token: String,
        rows: List<JsonObject>,
        baseUrl: String? = null,
    ): BulkImportResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/customers/bulk") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(JsonArray(rows))
        }
        return response.requireBody()
    }

    /** Downloads the gzipped JSON backup as raw bytes. */
    suspend fun downloadBackup(token: String, baseUrl: String? = null): ByteArray {
        val response = client.get("${resolveBaseUrl(baseUrl)}api/admin/system/backup") {
            bearerAuth(token)
        }
        if (!response.status.isSuccess()) {
            val text = runCatching { response.bodyAsText() }.getOrDefault("")
            val message = Regex(""""message"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
                ?: "Backup failed (${response.status.value})"
            throw ApiException(response.status.value, message)
        }
        return response.body<ByteArray>()
    }

    suspend fun restoreBackup(
        token: String,
        data: JsonObject,
        truncate: Boolean,
        baseUrl: String? = null,
    ): AdminMessageResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/admin/system/backup") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(RestoreRequest(data = data, truncate = truncate))
        }
        return response.requireBody()
    }

    suspend fun wipeData(
        token: String,
        confirmCode: String,
        baseUrl: String? = null,
    ): AdminMessageResponse {
        val response = client.post("${resolveBaseUrl(baseUrl)}api/admin/wipe-data") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(WipeRequest(confirmCode = confirmCode))
        }
        return response.requireBody()
    }

    private fun resolveBaseUrl(override: String?): String =
        ApiConfig.normalizeBaseUrl(override ?: apiConfig.defaultBaseUrl)
}
