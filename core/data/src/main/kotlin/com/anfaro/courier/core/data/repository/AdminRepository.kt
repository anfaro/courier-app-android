package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.Session
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.network.AdminApi
import com.anfaro.courier.core.network.ApiException
import com.anfaro.courier.core.network.SyncApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class RestorePreview(
    val data: JsonObject,
    val tableCounts: Map<String, Int>,
) {
    val totalRows: Int get() = tableCounts.values.sum()
}

/**
 * Extracts one table's rows (as flat objects) from a backup `.data`
 * payload. Returns null when the table is absent. Rows that are not
 * JSON objects are skipped.
 */
fun backupTableRows(data: JsonObject, table: String): List<JsonObject>? {
    val element = data[table] as? JsonArray ?: return null
    return element.mapNotNull { it as? JsonObject }
}

/** Parses CSV text with quoted-field support; returns rows of fields. */
fun parseCsv(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    fun endField() {
        row.add(field.toString())
        field.setLength(0)
    }
    fun endRow() {
        endField()
        rows.add(row)
        row = mutableListOf()
    }
    while (i < text.length) {
        val c = text[i]
        if (inQuotes) {
            if (c == '"') {
                if (i + 1 < text.length && text[i + 1] == '"') {
                    field.append('"')
                    i++
                } else {
                    inQuotes = false
                }
            } else {
                field.append(c)
            }
        } else {
            when (c) {
                '"' -> if (field.isEmpty()) inQuotes = true else field.append(c)
                ',' -> endField()
                '\r' -> {
                    endRow()
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                }
                '\n' -> endRow()
                else -> field.append(c)
            }
        }
        i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
    return rows.filter { fields -> fields.any { it.isNotBlank() } }
}

/** Converts CSV text (header row first) into JSON objects for bulk customer import. */
fun customersCsvToRows(text: String): Result<List<JsonObject>> {
    val rows = runCatching { parseCsv(text) }.getOrElse { return Result.failure(it) }
    if (rows.size < 2) {
        return Result.failure(IllegalArgumentException("CSV needs a header row and at least one data row"))
    }
    val headers = rows.first().map { it.trim() }
    if ("name" !in headers || "address" !in headers) {
        return Result.failure(IllegalArgumentException("CSV must include name and address columns"))
    }
    val objects = rows.drop(1).map { fields ->
        buildMap {
            headers.forEachIndexed { index, header ->
                put(header, fields.getOrElse(index) { "" }.trim())
            }
        }
    }
    val jsonRows = objects.map { map ->
        JsonObject(
            map.entries.associate { (key, value) -> key to JsonPrimitive(value) },
        )
    }
    return Result.success(jsonRows)
}

/** Serializes JSON rows to CSV with proper quoting. Nulls become empty fields. */
fun rowsToCsv(rows: List<JsonObject>): String {
    if (rows.isEmpty()) return ""
    val headers = rows.first().keys.toList()
    val lines = mutableListOf(headers.joinToString(",") { csvField(it) })
    for (row in rows) {
        lines.add(
            headers.joinToString(",") { header ->
                val value = row[header]
                val text = when {
                    value == null || value is JsonNull -> ""
                    value is JsonPrimitive -> value.content
                    else -> value.toString()
                }
                csvField(text)
            },
        )
    }
    return lines.joinToString("\n")
}

private fun csvField(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

/** Decompresses gzip backup bytes when needed and extracts the `.data` object. */
fun inspectBackupBytes(bytes: ByteArray): Result<RestorePreview> {
    return try {
        val isGzip = bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()
        val text = if (isGzip) {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes().decodeToString() }
        } else {
            bytes.decodeToString()
        }
        val root = Json.parseToJsonElement(text) as? JsonObject
            ?: return Result.failure(IllegalArgumentException("Invalid backup file"))
        val data = root["data"] as? JsonObject
            ?: return Result.failure(IllegalArgumentException("Invalid backup file: missing .data field"))
        val counts = data.entries.associate { (key, value) ->
            key to (value as? JsonArray)?.size.orZero()
        }
        Result.success(RestorePreview(data = data, tableCounts = counts))
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException("Invalid backup file: ${e.message ?: "could not be read"}"))
    }
}

private fun Int?.orZero(): Int = this ?: 0

@Singleton
class AdminRepository @Inject constructor(
    private val adminApi: AdminApi,
    private val syncApi: SyncApi,
    private val sessionStore: SessionStore,
) {
    val isSuperAdmin: Flow<Boolean> = sessionStore.session.map { session ->
        session?.user?.role == "superadmin"
    }

    suspend fun health(): Result<com.anfaro.courier.core.network.model.HealthResponse> =
        withAuth { session -> adminApi.health(session.token, session.baseUrl) }

    suspend fun listUsers(): Result<com.anfaro.courier.core.network.model.AdminUsersResponse> =
        withAuth { session -> adminApi.listUsers(session.token, session.baseUrl) }

    suspend fun userPerformance(
        userId: String,
    ): Result<com.anfaro.courier.core.network.model.UserPerformanceResponse> =
        withAuth { session -> adminApi.userPerformance(session.token, userId, session.baseUrl) }

    suspend fun databaseStats(): Result<com.anfaro.courier.core.network.model.DatabaseStatsResponse> =
        withAuth { session -> adminApi.databaseStats(session.token, session.baseUrl) }

    suspend fun maintenance(action: String, table: String? = null): Result<String> =
        withAuth { session ->
            adminApi.maintenance(session.token, action, table, session.baseUrl).message
                ?: "Done"
        }

    suspend fun logStats(): Result<com.anfaro.courier.core.network.model.LogStatsResponse> =
        withAuth { session -> adminApi.logStats(session.token, session.baseUrl) }

    suspend fun logs(
        type: String,
        query: String = "",
        page: Int = 0,
        pageSize: Int = 50,
    ): Result<com.anfaro.courier.core.network.model.AdminLogsResponse> =
        withAuth { session ->
            adminApi.logs(session.token, type, query, page, pageSize, session.baseUrl)
        }

    suspend fun exportCustomersCsv(): Result<String> = withAuth { session ->
        val rows = adminApi.exportCustomers(session.token, session.baseUrl)
        rowsToCsv(rows)
    }

    suspend fun exportClustersCsv(): Result<String> = withAuth { session ->
        val rows = adminApi.exportClusters(session.token, session.baseUrl)
        rowsToCsv(rows)
    }

    suspend fun importCustomersCsv(text: String): Result<String> {
        val rows = customersCsvToRows(text).getOrElse { return Result.failure(it) }
        return withAuth { session ->
            val response = adminApi.importCustomers(session.token, rows, session.baseUrl)
            response.message ?: "Imported ${rows.size} customers"
        }
    }

    suspend fun downloadBackup(): Result<ByteArray> =
        withAuth { session -> adminApi.downloadBackup(session.token, session.baseUrl) }

    suspend fun prepareRestore(bytes: ByteArray): Result<RestorePreview> =
        inspectBackupBytes(bytes)

    suspend fun restoreBackup(preview: RestorePreview, truncate: Boolean): Result<String> =
        withAuth { session ->
            val response = adminApi.restoreBackup(
                token = session.token,
                data = preview.data,
                truncate = truncate,
                baseUrl = session.baseUrl,
            )
            response.message ?: "Restore completed"
        }

    suspend fun createUser(
        name: String,
        email: String,
        password: String,
        role: String,
    ): Result<String> = withAuth { session ->
        adminApi.createUser(
            session.token,
            com.anfaro.courier.core.network.model.CreateUserRequest(name, email, password, role),
            session.baseUrl,
        ).message ?: "User created"
    }

    suspend fun updateUserRole(userId: String, role: String): Result<String> =
        withAuth { session ->
            adminApi.updateUser(
                session.token,
                userId,
                com.anfaro.courier.core.network.model.UpdateUserRequest(role = role),
                session.baseUrl,
            ).message ?: "User updated"
        }

    suspend fun resetUserPassword(userId: String, password: String): Result<String> =
        withAuth { session ->
            adminApi.updateUser(
                session.token,
                userId,
                com.anfaro.courier.core.network.model.UpdateUserRequest(password = password),
                session.baseUrl,
            ).message ?: "Password reset"
        }

    suspend fun deleteUser(userId: String): Result<String> = withAuth { session ->
        adminApi.deleteUser(session.token, userId, session.baseUrl).message ?: "User deleted"
    }

    suspend fun pruneLogs(type: String, olderThanDays: Int): Result<String> =
        withAuth { session ->
            val response = adminApi.pruneLogs(
                session.token,
                com.anfaro.courier.core.network.model.PruneLogsRequest(type, olderThanDays),
                session.baseUrl,
            )
            response.message ?: "Pruned ${response.deleted} entries"
        }

    suspend fun tableBrowser(
        table: String,
        page: Int = 0,
        pageSize: Int = 50,
        q: String = "",
    ): Result<com.anfaro.courier.core.network.model.TableBrowserResponse> =
        withAuth { session -> adminApi.tableBrowser(session.token, table, page, pageSize, q, session.baseUrl) }

    suspend fun syncInspector(
        page: Int = 0,
        pageSize: Int = 50,
    ): Result<com.anfaro.courier.core.network.model.SyncInspectorResponse> =
        withAuth { session -> adminApi.syncInspector(session.token, page, pageSize, session.baseUrl) }

    suspend fun geocodeMissing(limit: Int): Result<String> = withAuth { session ->
        val response = adminApi.geocodeMissing(session.token, limit, session.baseUrl)
        val base = response.message ?: "Geocoding done"
        if (response.remaining > 0) "$base · ${response.remaining} remaining" else base
    }

    suspend fun bulkDeleteCustomers(ids: List<String>): Result<String> =
        withAuth { session ->
            adminApi.bulkDeleteCustomers(session.token, ids, session.baseUrl).message ?: "Deleted"
        }

    suspend fun bulkDeleteClusters(ids: List<String>): Result<String> =
        withAuth { session ->
            adminApi.bulkDeleteClusters(session.token, ids, session.baseUrl).message ?: "Deleted"
        }

    suspend fun bulkAssignCluster(
        customerIds: List<String>,
        clusterId: String,
        add: Boolean,
    ): Result<String> = withAuth { session ->
        adminApi.bulkAssignCluster(session.token, customerIds, clusterId, add, session.baseUrl).message
            ?: "Cluster assignments updated"
    }

    /** Exports one table as CSV by filtering the full backup payload. */
    suspend fun exportTableCsv(table: String): Result<String> {
        val bytes = downloadBackup().getOrElse { return Result.failure(it) }
        val preview = inspectBackupBytes(bytes).getOrElse { return Result.failure(it) }
        val rows = backupTableRows(preview.data, table)
            ?: return Result.failure(IllegalArgumentException("Table not in backup: $table"))
        return Result.success(rowsToCsv(rows))
    }

    suspend fun wipeData(): Result<String> =
        withAuth { session ->
            val response = adminApi.wipeData(session.token, "CONFIRM-WIPE", session.baseUrl)
            response.message ?: "System data wiped successfully."
        }

    /**
     * Runs [call] with the stored session token; on a 401 refreshes the token
     * once (rotating it in [SessionStore]) and retries, mirroring SyncEngine.
     */
    private suspend fun <T> withAuth(call: suspend (Session) -> T): Result<T> {
        val session = sessionStore.session.value
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            Result.success(call(session))
        } catch (e: ApiException) {
            if (e.statusCode != 401) {
                Result.failure(e)
            } else {
                try {
                    val refreshed = syncApi.refresh(token = session.token, baseUrl = session.baseUrl)
                    val mergedUser = session.user.copy(
                        name = refreshed.user.name.ifBlank { session.user.name },
                        email = refreshed.user.email.ifBlank { session.user.email },
                        role = refreshed.user.role.ifBlank { session.user.role },
                        rate = refreshed.user.rate ?: session.user.rate,
                        targetSystem = refreshed.user.targetSystem ?: session.user.targetSystem,
                        getGeocode = refreshed.user.getGeocode ?: session.user.getGeocode,
                    )
                    val newSession = session.copy(
                        token = refreshed.token,
                        user = mergedUser,
                        expiresAt = refreshed.expiresAt ?: session.expiresAt,
                    )
                    sessionStore.save(newSession)
                    Result.success(call(newSession))
                } catch (refreshError: Exception) {
                    Result.failure(refreshError)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
