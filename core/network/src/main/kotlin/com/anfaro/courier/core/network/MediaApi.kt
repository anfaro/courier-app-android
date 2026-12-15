package com.anfaro.courier.core.network

import com.anfaro.courier.core.network.model.UploadResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.plugins.timeout
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.http.isSuccess
import io.ktor.client.statement.bodyAsText
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaApi @Inject constructor(
    private val client: HttpClient,
    private val apiConfig: ApiConfig,
) {
    /**
     * Uploads one house photo to `/api/upload` (multipart field `file`).
     * The backend accepts the mobile Bearer token via `getCLIToken`, validates
     * mime/size, and returns `{ url }` for the stored image.
     */
    suspend fun uploadHousePhoto(
        token: String,
        bytes: ByteArray,
        filename: String,
        contentType: String,
        baseUrl: String? = null,
    ): String {
        val response = client.submitFormWithBinaryData(
            url = "${resolveBaseUrl(baseUrl)}api/upload",
            formData = formData {
                append(
                    key = "file",
                    value = bytes,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf(contentType),
                        HttpHeaders.ContentDisposition to listOf("filename=\"$filename\""),
                    ),
                )
            },
        ) {
            bearerAuth(token)
            timeout {
                requestTimeoutMillis = 120_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 120_000
            }
        }
        if (!response.status.isSuccess()) {
            val text = runCatching { response.bodyAsText() }.getOrDefault("")
            val message = Regex(""""message"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
            throw ApiException(
                response.status.value,
                message ?: "Upload failed (${response.status.value})",
            )
        }
        val body: UploadResponse = response.requireBody()
        return body.url?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Upload response did not include a URL")
    }

    private fun resolveBaseUrl(override: String?): String =
        ApiConfig.normalizeBaseUrl(override ?: apiConfig.defaultBaseUrl)
}
