package com.anfaro.courier.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class LoginRequest(
    val email: String,
    val usernameOrEmail: String,
    val password: String,
    @SerialName("device_name") val deviceName: String? = null,
)

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String = "courier",
    val rate: Int? = null,
    val targetSystem: Boolean? = null,
    val getGeocode: Boolean? = null,
)

@Serializable
data class LoginResponse(
    val token: String,
    val user: UserDto,
    val expiresAt: String? = null,
)

@Serializable
data class ApiErrorBody(
    val message: String? = null,
    val error: String? = null,
)

@Serializable
data class MobileProfileDto(
    val id: String? = null,
    val name: String,
    val email: String,
    val role: String? = null,
    val rate: Int? = null,
    val targetSystem: Boolean? = null,
    val getGeocode: Boolean? = null,
    val version: Int? = null,
    val updatedAt: String? = null,
)

@Serializable
data class MeResponse(
    val user: MobileProfileDto,
    val serverTime: String? = null,
)

@Serializable
data class PullChangeDto(
    val seq: Long = 0,
    val entity: String,
    val entityId: String,
    val op: String = "upsert",
    val data: JsonObject? = null,
    val timestamp: String? = null,
)

@Serializable
data class PullResponse(
    val mode: String = "incremental",
    val cursor: Long = 0,
    val hasMore: Boolean = false,
    val serverTime: String? = null,
    val changes: List<PullChangeDto> = emptyList(),
)

@Serializable
data class PushMutationDto(
    @SerialName("clientMutationId") val clientMutationId: String,
    val type: String,
    val entityId: String? = null,
    val payload: JsonObject? = null,
    val baseVersion: Int? = null,
)

@Serializable
data class PushRequest(
    val mutations: List<PushMutationDto>,
)

@Serializable
data class PushResultDto(
    val clientMutationId: String,
    val type: String? = null,
    val entity: String? = null,
    val entityId: String? = null,
    val status: String,
    val data: JsonObject? = null,
    val version: Int? = null,
    val error: String? = null,
    val code: String? = null,
    val current: JsonObject? = null,
    val extra: JsonObject? = null,
    val replayed: Boolean? = null,
)

@Serializable
data class PushResponse(
    val results: List<PushResultDto> = emptyList(),
    val serverTime: String? = null,
)

@Serializable
data class ResolveMapRequest(
    val url: String,
)

@Serializable
data class ResolveMapResponse(
    val lat: String? = null,
    val lng: String? = null,
    val error: String? = null,
    val message: String? = null,
)

@Serializable
data class OsrmRouteResponse(
    val code: String? = null,
    val routes: List<OsrmRouteDto> = emptyList(),
    val message: String? = null,
)

@Serializable
data class OsrmRouteDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometryDto? = null,
)

@Serializable
data class OsrmGeometryDto(
    val coordinates: List<List<Double>> = emptyList(),
)

@Serializable
data class UploadResponse(
    val message: String? = null,
    val url: String? = null,
)
