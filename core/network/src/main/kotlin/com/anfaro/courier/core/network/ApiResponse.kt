package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.ApiErrorBody
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

internal suspend inline fun <reified T> HttpResponse.requireBody(): T {
    if (status.isSuccess()) return body()
    val text = runCatching { bodyAsText() }.getOrDefault("")
    val error = runCatching {
        Json { ignoreUnknownKeys = true }.decodeFromString<ApiErrorBody>(text)
    }.getOrNull()
    val message = error?.message ?: error?.error ?: when (status.value) {
        401 -> "Session expired. Please log in again."
        403 -> "Access denied"
        404 -> "Server endpoint not found"
        429 -> "Too many requests. Please try again later."
        else -> "Request failed (${status.value})"
    }
    throw ApiException(status.value, message)
}
