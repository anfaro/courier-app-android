package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private fun JsonObjectBuilder.putNullable(key: String, value: String?) {
    if (value == null) put(key, JsonNull) else put(key, value)
}

object MutationPayloads {
    fun customer(entity: CustomerEntity, clusterIds: List<String>): JsonObject = buildJsonObject {
        put("id", entity.id)
        put("name", entity.name)
        putNullable("phoneNumber", entity.phoneNumber)
        put("address", entity.address)
        putNullable("latitude", entity.latitude)
        putNullable("longitude", entity.longitude)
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

    fun deleteById(id: String): JsonObject = buildJsonObject {
        put("id", id)
    }
}
