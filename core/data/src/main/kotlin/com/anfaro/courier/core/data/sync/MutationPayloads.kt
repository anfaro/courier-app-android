package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

private fun JsonObjectBuilder.putNullable(key: String, value: String?) {
    if (value == null) put(key, JsonNull) else put(key, value)
}

/**
 * Parses a customer's house photo URLs from its stored JSON array, falling
 * back to the primary URL when the array is missing/empty. Mirrors the
 * backend `parseHousePictures` helper.
 */
fun housePhotoUrls(entity: CustomerEntity): List<String> {
    val raw = entity.housePicturesJson
    if (!raw.isNullOrBlank()) {
        val parsed = runCatching {
            Json.parseToJsonElement(raw) as? JsonArray
        }.getOrNull()
        val urls = parsed?.mapNotNull { element ->
            (element as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }.orEmpty()
        if (urls.isNotEmpty()) return urls
    }
    val primary = entity.housePictureUrl?.trim()?.takeIf { it.isNotEmpty() }
    return if (primary != null) listOf(primary) else emptyList()
}

/** Keeps only http(s) URLs, trims, and de-duplicates preserving order (backend parity). */
fun sanitizePhotoUrls(urls: List<String>): List<String> {
    val seen = LinkedHashSet<String>()
    for (url in urls) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) continue
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            continue
        }
        seen.add(trimmed)
    }
    return seen.toList()
}

fun housePhotoUrlsJson(urls: List<String>): String? =
    if (urls.isEmpty()) null else JsonArray(urls.map { JsonPrimitive(it) }).toString()

object MutationPayloads {
    fun customer(entity: CustomerEntity, clusterIds: List<String>): JsonObject = buildJsonObject {
        val photos = housePhotoUrls(entity)
        put("id", entity.id)
        put("name", entity.name)
        putNullable("phoneNumber", entity.phoneNumber)
        put("address", entity.address)
        putNullable("latitude", entity.latitude)
        putNullable("longitude", entity.longitude)
        if (entity.locationAccuracy != null) put("locationAccuracy", entity.locationAccuracy)
        putNullable("geocodeSource", entity.geocodeSource)
        put("kind", com.anfaro.courier.core.data.repository.SystemCustomers.normalize(entity.kind))
        putNullable("housePictureUrl", entity.housePictureUrl ?: photos.firstOrNull())
        put(
            "housePictures",
            JsonArray(photos.map { JsonPrimitive(it) }),
        )
        putNullable("landmark", entity.landmark)
        putNullable("accessInfo", entity.accessInfo)
        putNullable("notes", entity.notes)
        put(
            "clusterIds",
            JsonArray(clusterIds.distinct().map { JsonPrimitive(it) }),
        )
    }

    fun cluster(entity: ClusterEntity): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("name", entity.name)
        putNullable("notes", entity.notes)
    }

    fun profile(
        name: String,
        rate: Int,
        targetSystem: Boolean,
        getGeocode: Boolean,
    ): JsonObject = buildJsonObject {
        put("name", name)
        put("rate", rate)
        put("targetSystem", targetSystem)
        put("getGeocode", getGeocode)
    }

    /**
     * Session totals are derived by the backend from deliveries, so the client
     * only sends identity, date, and finalized flag.
     */
    /** Returns a copy of [payload] with a string field set (sync repair pass). */
    fun withStringField(payload: JsonObject, key: String, value: String): JsonObject =
        buildJsonObject {
            payload.forEach { (k, v) -> if (k != key) put(k, v) }
            put(key, value)
        }

    fun session(entity: SessionEntity): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("date", entity.date)
        put("finalized", entity.finalized)
    }

    fun incoming(entity: IncomingEntity): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("sessionId", entity.sessionId)
        put("time", Instant.ofEpochMilli(entity.time).toString())
        put("packages", entity.packages)
    }

    fun sessionDelivery(
        entity: SessionDeliveryEntity,
        latitude: String? = null,
        longitude: String? = null,
        locationAccuracy: Int? = null,
    ): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("sessionId", entity.sessionId)
        put("incomingId", entity.incomingId)
        put("customerId", entity.customerId)
        put("packages", entity.packages)
        put("status", entity.status)
        val statusAt = entity.statusAt
        if (statusAt != null) {
            put("statusAt", Instant.ofEpochMilli(statusAt).toString())
        } else {
            put("statusAt", JsonNull)
        }
        entity.createdAt?.let { put("createdAt", Instant.ofEpochMilli(it).toString()) }
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        if (locationAccuracy != null) put("locationAccuracy", locationAccuracy)
    }

    fun customerVisit(entity: CustomerVisitEntity): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("customerId", entity.customerId)
        putNullable("notes", entity.notes)
        put("visitedAt", Instant.ofEpochMilli(entity.visitedAt).toString())
        val checkedOutAt = entity.checkedOutAt
        if (checkedOutAt == null) {
            put("checkedOutAt", JsonNull)
        } else {
            put("checkedOutAt", Instant.ofEpochMilli(checkedOutAt).toString())
        }
    }

    fun savedRoute(entity: SavedRouteEntity, customerIds: List<String>): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("name", entity.name)
        put(
            "customerIds",
            JsonArray(customerIds.distinct().map { JsonPrimitive(it) }),
        )
        putNullable("startLat", entity.startLat)
        putNullable("startLng", entity.startLng)
        putNullable("endLat", entity.endLat)
        putNullable("endLng", entity.endLng)
    }

    fun salaryPayout(entity: com.anfaro.courier.core.database.entity.SalaryPayoutEntity): JsonObject =
        buildJsonObject {
            put("id", entity.id)
            put("userId", entity.userId)
            put("periodStart", entity.periodStart)
            put("periodEnd", entity.periodEnd)
            putNullable("expectedPayDate", entity.expectedPayDate)
            put("status", entity.status)
            if (entity.expectedSnapshot != null) put("expectedSnapshot", entity.expectedSnapshot)
            if (entity.transferredAmount != null) put("transferredAmount", entity.transferredAmount)
            if (entity.bonusReceived != null) put("bonusReceived", entity.bonusReceived)
            putNullable("receivedDate", entity.receivedDate)
            putNullable("method", entity.method)
            putNullable("note", entity.note)
        }

    fun salaryAdjustment(entity: com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity): JsonObject =
        buildJsonObject {
            put("id", entity.id)
            put("userId", entity.userId)
            put("periodStart", entity.periodStart)
            put("type", entity.type)
            put("amount", entity.amount)
            put("label", entity.label)
            putNullable("note", entity.note)
        }

    fun expense(entity: com.anfaro.courier.core.database.entity.ExpenseEntity): JsonObject =
        buildJsonObject {
            put("id", entity.id)
            put("userId", entity.userId)
            put("date", entity.date)
            put("category", entity.category)
            put("amount", entity.amount)
            putNullable("note", entity.note)
        }

    /**
     * Atomic server-side split/convert: one mutation decrements (or, when
     * [targetCustomerId] is set on a full-consume, converts) the original
     * row and creates the assigned row server-side — no disconnected
     * delete+create pair for retries to corrupt.
     */
    fun sessionDeliverySplit(
        entity: SessionDeliveryEntity,
        splitCount: Int,
        targetStatus: String,
        targetCustomerId: String? = null,
        statusAtMillis: Long? = null,
        createdAtMillis: Long? = null,
        latitude: String? = null,
        longitude: String? = null,
        locationAccuracy: Int? = null,
    ): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("sessionId", entity.sessionId)
        put("incomingId", entity.incomingId)
        put("packages", entity.packages)
        put("status", targetStatus)
        if (statusAtMillis != null) {
            put("statusAt", Instant.ofEpochMilli(statusAtMillis).toString())
        } else {
            put("statusAt", JsonNull)
        }
        if (createdAtMillis != null) {
            put("createdAt", Instant.ofEpochMilli(createdAtMillis).toString())
        }
        put("splitCount", splitCount)
        if (targetCustomerId != null) put("customerId", targetCustomerId)
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        if (locationAccuracy != null) put("locationAccuracy", locationAccuracy)
    }

    fun deleteById(id: String): JsonObject = buildJsonObject {
        put("id", id)
    }
}
