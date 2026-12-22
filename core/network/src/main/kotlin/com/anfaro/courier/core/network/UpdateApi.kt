package com.anfaro.courier.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.http.ContentType
import io.ktor.http.contentLength
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.readAvailable
import com.anfaro.courier.core.network.model.GitHubReleaseDto
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Anonymous GitHub Releases client for the in-app updater. The repo is
 * public, so no auth token is needed. GitHub requires a User-Agent header.
 */
@Singleton
class UpdateApi @Inject constructor(
    private val client: HttpClient,
) {
    suspend fun listReleases(owner: String, repo: String): List<GitHubReleaseDto> {
        val response = client.get("https://api.github.com/repos/$owner/$repo/releases") {
            header("User-Agent", "CourierUpdater")
            accept(ContentType.Application.Json)
            url {
                parameters.append("per_page", "10")
            }
            timeout {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
            }
        }
        return response.requireBody()
    }

    /** Fetches a small text asset (SHA256SUMS.txt) from a release download URL. */
    suspend fun downloadText(url: String): String {
        val response = client.get(url) {
            header("User-Agent", "CourierUpdater")
            timeout {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
            }
        }
        return response.body<String>()
    }

    /**
     * Streams [url] to [dest], reporting progress 0..1 (or null when the
     * size is unknown). Long timeout for large APKs on slow networks.
     */
    suspend fun downloadToFile(
        url: String,
        dest: File,
        onProgress: (Float?) -> Unit,
    ) {
        dest.parentFile?.mkdirs()
        client.prepareGet(url) {
            header("User-Agent", "CourierUpdater")
            timeout {
                requestTimeoutMillis = 600_000
                socketTimeoutMillis = 600_000
                connectTimeoutMillis = 15_000
            }
        }.execute { response ->
            val total = response.contentLength() ?: -1L
            val channel = response.bodyAsChannel()
            dest.outputStream().use { out ->
                val buffer = ByteArray(8 * 1024)
                var downloaded = 0L
                while (true) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    downloaded += read
                    onProgress(if (total > 0) downloaded.toFloat() / total else null)
                }
            }
            onProgress(1f)
        }
    }
}
