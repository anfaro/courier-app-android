package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.ProfileEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SalaryPayoutEntity
import com.anfaro.courier.core.database.entity.ExpenseEntity
import com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.OffsetDateTime

internal fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content

internal fun JsonObject.intOrNull(key: String): Int? =
    (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.intOrNull

internal fun JsonObject.booleanOrNull(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.booleanOrNull

internal fun JsonObject.arrayAsJsonString(key: String): String? =
    (this[key] as? JsonArray)?.toString()

fun parseIsoMillis(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    val trimmed = value.trim()
    return runCatching { Instant.parse(trimmed).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
        .getOrNull()
}

fun customerFromJson(obj: JsonObject): CustomerEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val name = obj.stringOrNull("name") ?: return null
    return CustomerEntity(
        id = id,
        name = name,
        phoneNumber = obj.stringOrNull("phoneNumber"),
        address = obj.stringOrNull("address").orEmpty(),
        latitude = obj.stringOrNull("latitude"),
        longitude = obj.stringOrNull("longitude"),
        housePictureUrl = obj.stringOrNull("housePictureUrl"),
        housePicturesJson = obj.arrayAsJsonString("housePictures"),
        validHousePictureUrl = obj.booleanOrNull("validHousePictureUrl"),
        locationAccuracy = obj.intOrNull("locationAccuracy"),
        geocodeSource = obj.stringOrNull("geocodeSource"),
        kind = com.anfaro.courier.core.data.repository.SystemCustomers.normalize(
            obj.stringOrNull("kind") ?: if (id == com.anfaro.courier.core.data.repository.PlaceholderCustomer.ID) "placeholder" else null,
        ),
        landmark = obj.stringOrNull("landmark"),
        accessInfo = obj.stringOrNull("accessInfo"),
        notes = obj.stringOrNull("notes"),
        shareToken = obj.stringOrNull("shareToken"),
        shareTokenExpiresAt = parseIsoMillis(obj.stringOrNull("shareTokenExpiresAt")),
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

/**
 * Merges a freshly parsed customer payload onto the existing Room row.
 * Fields ABSENT from [obj] keep their existing values instead of being
 * defaulted away — partial payloads (geo side-effects, stale snapshots)
 * must never clobber photos/name/address/coords.
 */
fun mergeCustomerPayload(
    existing: CustomerEntity,
    parsed: CustomerEntity,
    obj: JsonObject,
): CustomerEntity {
    fun has(key: String) = obj.containsKey(key)
    val hasPhotos = has("housePictures") || has("housePictureUrl")
    return existing.copy(
        name = parsed.name,
        phoneNumber = if (has("phoneNumber")) parsed.phoneNumber else existing.phoneNumber,
        address = if (has("address")) parsed.address else existing.address,
        latitude = if (has("latitude")) parsed.latitude else existing.latitude,
        longitude = if (has("longitude")) parsed.longitude else existing.longitude,
        housePictureUrl = when {
            has("housePictureUrl") -> parsed.housePictureUrl
            hasPhotos -> null
            else -> existing.housePictureUrl
        },
        housePicturesJson = if (has("housePictures")) parsed.housePicturesJson else existing.housePicturesJson,
        validHousePictureUrl = if (has("validHousePictureUrl")) parsed.validHousePictureUrl else existing.validHousePictureUrl,
        locationAccuracy = if (has("locationAccuracy")) parsed.locationAccuracy else existing.locationAccuracy,
        geocodeSource = if (has("geocodeSource")) parsed.geocodeSource else existing.geocodeSource,
        kind = if (has("kind")) parsed.kind else existing.kind,
        landmark = if (has("landmark")) parsed.landmark else existing.landmark,
        accessInfo = if (has("accessInfo")) parsed.accessInfo else existing.accessInfo,
        notes = if (has("notes")) parsed.notes else existing.notes,
        shareToken = if (has("shareToken")) parsed.shareToken else existing.shareToken,
        shareTokenExpiresAt = if (has("shareTokenExpiresAt")) parsed.shareTokenExpiresAt else existing.shareTokenExpiresAt,
        createdAt = if (has("createdAt")) parsed.createdAt ?: existing.createdAt else existing.createdAt,
        updatedAt = if (has("updatedAt")) parsed.updatedAt ?: existing.updatedAt else existing.updatedAt,
        serverVersion = if (has("version")) parsed.serverVersion else existing.serverVersion,
    )
}

fun clusterFromJson(obj: JsonObject): ClusterEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val name = obj.stringOrNull("name") ?: return null
    return ClusterEntity(
        id = id,
        name = name,
        notes = obj.stringOrNull("notes"),
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun customerClusterFromJson(
    obj: JsonObject?,
    entityId: String? = null,
): CustomerClusterEntity? {
    val fallback = entityId?.split(":")?.takeIf { it.size == 2 }
    val customerId = obj?.stringOrNull("customerId") ?: fallback?.get(0) ?: return null
    val clusterId = obj?.stringOrNull("clusterId") ?: fallback?.get(1) ?: return null
    return CustomerClusterEntity(
        customerId = customerId,
        clusterId = clusterId,
        serverVersion = obj?.intOrNull("version") ?: 0,
    )
}

fun customerVisitFromJson(obj: JsonObject): CustomerVisitEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val customerId = obj.stringOrNull("customerId") ?: return null
    return CustomerVisitEntity(
        id = id,
        customerId = customerId,
        userId = obj.stringOrNull("userId"),
        userName = obj.stringOrNull("userName"),
        visitedAt = parseIsoMillis(obj.stringOrNull("visitedAt")) ?: 0L,
        checkedOutAt = parseIsoMillis(obj.stringOrNull("checkedOutAt")),
        notes = obj.stringOrNull("notes"),
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun sessionFromJson(obj: JsonObject): SessionEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val userId = obj.stringOrNull("userId") ?: return null
    return SessionEntity(
        id = id,
        userId = userId,
        date = obj.stringOrNull("date").orEmpty(),
        totalPackages = obj.stringOrNull("totalPackages") ?: "0",
        deliveredPackages = obj.stringOrNull("deliveredPackages") ?: "0",
        finalized = obj.booleanOrNull("finalized") ?: false,
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun incomingFromJson(obj: JsonObject): IncomingEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val sessionId = obj.stringOrNull("sessionId") ?: return null
    return IncomingEntity(
        id = id,
        sessionId = sessionId,
        time = parseIsoMillis(obj.stringOrNull("time")) ?: 0L,
        packages = obj.stringOrNull("packages") ?: "0",
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun sessionDeliveryFromJson(obj: JsonObject): SessionDeliveryEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val sessionId = obj.stringOrNull("sessionId") ?: return null
    val incomingId = obj.stringOrNull("incomingId") ?: return null
    val customerId = obj.stringOrNull("customerId") ?: return null
    return SessionDeliveryEntity(
        id = id,
        sessionId = sessionId,
        incomingId = incomingId,
        customerId = customerId,
        packages = obj.stringOrNull("packages") ?: "1",
        status = obj.stringOrNull("status") ?: "pending",
        statusAt = parseIsoMillis(obj.stringOrNull("statusAt")),
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun salaryPayoutFromJson(obj: JsonObject): SalaryPayoutEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val userId = obj.stringOrNull("userId") ?: return null
    return SalaryPayoutEntity(
        id = id,
        userId = userId,
        periodStart = obj.stringOrNull("periodStart") ?: return null,
        periodEnd = obj.stringOrNull("periodEnd") ?: "",
        expectedPayDate = obj.stringOrNull("expectedPayDate"),
        status = obj.stringOrNull("status") ?: "expected",
        expectedSnapshot = obj.intOrNull("expectedSnapshot"),
        transferredAmount = obj.intOrNull("transferredAmount"),
        bonusReceived = obj.intOrNull("bonusReceived"),
        receivedDate = obj.stringOrNull("receivedDate"),
        method = obj.stringOrNull("method"),
        note = obj.stringOrNull("note"),
        serverVersion = obj.intOrNull("version") ?: 0,
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
    )
}

fun salaryAdjustmentFromJson(obj: JsonObject): SalaryAdjustmentEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val userId = obj.stringOrNull("userId") ?: return null
    return SalaryAdjustmentEntity(
        id = id,
        userId = userId,
        periodStart = obj.stringOrNull("periodStart") ?: return null,
        type = obj.stringOrNull("type") ?: "bonus",
        amount = obj.intOrNull("amount") ?: 0,
        label = obj.stringOrNull("label") ?: "",
        note = obj.stringOrNull("note"),
        createdBy = obj.stringOrNull("createdBy"),
        serverVersion = obj.intOrNull("version") ?: 0,
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
    )
}

fun expenseFromJson(obj: JsonObject): ExpenseEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val userId = obj.stringOrNull("userId") ?: return null
    return ExpenseEntity(
        id = id,
        userId = userId,
        date = obj.stringOrNull("date") ?: return null,
        category = obj.stringOrNull("category") ?: "",
        amount = obj.intOrNull("amount") ?: 0,
        note = obj.stringOrNull("note"),
        serverVersion = obj.intOrNull("version") ?: 0,
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(obj.stringOrNull("updatedAt")) ?: 0L,
    )
}

fun savedRouteFromJson(obj: JsonObject): SavedRouteEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val userId = obj.stringOrNull("userId") ?: return null
    val name = obj.stringOrNull("name") ?: return null
    return SavedRouteEntity(
        id = id,
        userId = userId,
        name = name,
        customerIdsJson = obj.arrayAsJsonString("customerIds") ?: "[]",
        startLat = obj.stringOrNull("startLat"),
        startLng = obj.stringOrNull("startLng"),
        endLat = obj.stringOrNull("endLat"),
        endLng = obj.stringOrNull("endLng"),
        createdAt = parseIsoMillis(obj.stringOrNull("createdAt")) ?: 0L,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}

fun profileFromJson(obj: JsonObject): ProfileEntity? {
    val id = obj.stringOrNull("id") ?: return null
    val name = obj.stringOrNull("name") ?: return null
    val email = obj.stringOrNull("email") ?: return null
    return ProfileEntity(
        id = id,
        name = name,
        email = email,
        role = obj.stringOrNull("role") ?: "courier",
        rate = obj.intOrNull("rate") ?: 1500,
        targetSystem = obj.booleanOrNull("targetSystem") ?: true,
        getGeocode = obj.booleanOrNull("getGeocode") ?: true,
        serverVersion = obj.intOrNull("version") ?: 0,
    )
}
