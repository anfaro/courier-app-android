package com.anfaro.courier.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Dns
import java.net.Inet6Address
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

/** Which stage of reaching the server failed (or succeeded). */
enum class ConnectionStage { DNS, CONNECT, TLS, READ, HTTP, OK }

data class ConnectionTestResult(
    /** Full probe URL used (scheme://host[:port]/api/mobile/me). */
    val url: String,
    val stage: ConnectionStage,
    /** The HTTP status when the server answered (401 is expected unauthenticated). */
    val httpStatus: Int?,
    /** Resolved addresses (IPv4 first), empty when DNS failed. */
    val addresses: List<String>,
    /** Wall-clock milliseconds for the whole probe. */
    val elapsedMs: Long,
    /** Human-readable cause for failures. */
    val detail: String?,
    /** True when any resolved address is IPv6 (hint for happy-eyeballs stalls). */
    val hasIpv6: Boolean,
)

/**
 * Tiny probe client used only by the Settings "Test connection"
 * diagnostic. Deliberately separate from the main HttpClient so its
 * OkHttp event timings (DNS/connect/read) are attributable, and its
 * timeouts are short enough to fail fast with a classification.
 */
@Singleton
class ConnectionDiagnostics @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun test(baseUrl: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val normalized = ApiConfig.normalizeBaseUrl(baseUrl)
        val probeUrl = normalized + "api/mobile/me"
        val host = runCatching { java.net.URI(normalized).host }.getOrNull().orEmpty()
        val started = System.currentTimeMillis()

        // Stage 1: DNS (explicit, so a resolver failure is unambiguous).
        val addresses: List<InetAddress> = try {
            Dns.SYSTEM.lookup(host)
        } catch (e: UnknownHostException) {
            return@withContext ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.DNS,
                httpStatus = null,
                addresses = emptyList(),
                elapsedMs = System.currentTimeMillis() - started,
                detail = e.message ?: "Unknown host: $host",
                hasIpv6 = false,
            )
        } catch (e: Exception) {
            return@withContext ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.DNS,
                httpStatus = null,
                addresses = emptyList(),
                elapsedMs = System.currentTimeMillis() - started,
                detail = "${e.javaClass.simpleName}: ${e.message}",
                hasIpv6 = false,
            )
        }
        val addressStrings = addresses
            .sortedBy { if (it is Inet6Address) 1 else 0 }
            .map { it.hostAddress ?: it.toString() }
        val hasIpv6 = addresses.any { it is Inet6Address }

        // Stage 2: HTTPS GET (no auth -> server should answer 401 quickly).
        try {
            val request = Request.Builder().url(probeUrl)
                .header("User-Agent", "CourierDiagnostics")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - started
                val ok = response.code == 401 || response.isSuccessful
                ConnectionTestResult(
                    url = probeUrl,
                    stage = if (ok) ConnectionStage.OK else ConnectionStage.HTTP,
                    httpStatus = response.code,
                    addresses = addressStrings,
                    elapsedMs = elapsed,
                    detail = if (ok) null else "HTTP ${response.code}",
                    hasIpv6 = hasIpv6,
                )
            }
        } catch (e: SocketTimeoutException) {
            ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.CONNECT,
                httpStatus = null,
                addresses = addressStrings,
                elapsedMs = System.currentTimeMillis() - started,
                detail = "Connect/read timed out: ${e.message}",
                hasIpv6 = hasIpv6,
            )
        } catch (e: UnknownHostException) {
            ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.DNS,
                httpStatus = null,
                addresses = addressStrings,
                elapsedMs = System.currentTimeMillis() - started,
                detail = e.message ?: "Unknown host: $host",
                hasIpv6 = hasIpv6,
            )
        } catch (e: javax.net.ssl.SSLException) {
            ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.TLS,
                httpStatus = null,
                addresses = addressStrings,
                elapsedMs = System.currentTimeMillis() - started,
                detail = "${e.javaClass.simpleName}: ${e.message}",
                hasIpv6 = hasIpv6,
            )
        } catch (e: Exception) {
            ConnectionTestResult(
                url = probeUrl,
                stage = ConnectionStage.CONNECT,
                httpStatus = null,
                addresses = addressStrings,
                elapsedMs = System.currentTimeMillis() - started,
                detail = "${e.javaClass.simpleName}: ${e.message}",
                hasIpv6 = hasIpv6,
            )
        }
    }
}
