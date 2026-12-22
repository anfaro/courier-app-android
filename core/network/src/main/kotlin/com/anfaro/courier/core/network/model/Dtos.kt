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

@Serializable
data class AdminMessageResponse(
    val message: String? = null,
    val error: String? = null,
)

@Serializable
data class HealthStatDto(
    val label: String = "",
    val value: Long = 0,
    val icon: String? = null,
)

@Serializable
data class HealthResponse(
    val stats: List<HealthStatDto> = emptyList(),
)

@Serializable
data class AdminUserDto(
    val id: String,
    val name: String = "",
    val email: String = "",
    val role: String = "courier",
    val isActive: Boolean? = null,
)

@Serializable
data class AdminUsersResponse(
    val users: List<AdminUserDto> = emptyList(),
)

@Serializable
data class UserPerformanceUserDto(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "courier",
    val rate: Int? = null,
)

@Serializable
data class UserPerformanceDeliveryDto(
    val totalSessions: Int = 0,
    val totalAssigned: Int = 0,
    val totalDelivered: Int = 0,
    val deliveryRate: Double = 0.0,
)

@Serializable
data class DailyBreakdownDto(
    val date: String = "",
    val delivered: Int = 0,
    val earnings: Long = 0,
)

@Serializable
data class UserPerformanceEarningsDto(
    val totalEarnings: Long = 0,
    val ratePerPackage: Int = 0,
    val cutoffStart: String? = null,
    val cutoffEnd: String? = null,
    val dailyBreakdown: List<DailyBreakdownDto> = emptyList(),
)

@Serializable
data class RecentVisitDto(
    val id: String = "",
    val customerName: String? = null,
    val visitedAt: String? = null,
    val checkedOutAt: String? = null,
)

@Serializable
data class UserPerformanceVisitsDto(
    val totalVisits: Int = 0,
    val recentVisits: List<RecentVisitDto> = emptyList(),
)

@Serializable
data class RecentSessionDto(
    val id: String = "",
    val date: String = "",
    val totalPackages: Int = 0,
    val deliveredPackages: Int = 0,
    val finalized: Boolean = false,
)

@Serializable
data class UserPerformanceResponse(
    val user: UserPerformanceUserDto = UserPerformanceUserDto(),
    val delivery: UserPerformanceDeliveryDto = UserPerformanceDeliveryDto(),
    val earnings: UserPerformanceEarningsDto = UserPerformanceEarningsDto(),
    val visits: UserPerformanceVisitsDto = UserPerformanceVisitsDto(),
    val recentSessions: List<RecentSessionDto> = emptyList(),
)

@Serializable
data class DatabaseTableStatDto(
    val table_name: String = "",
    val row_count: Long = 0,
)

@Serializable
data class DatabaseStatsResponse(
    val tables: List<DatabaseTableStatDto> = emptyList(),
    val totalRows: Long = 0,
)

@Serializable
data class LogStatsBucketDto(
    val today: Int = 0,
    val week: Int = 0,
    val total: Int = 0,
)

@Serializable
data class LogStatsResponse(
    val activity: LogStatsBucketDto = LogStatsBucketDto(),
    val errors: LogStatsBucketDto = LogStatsBucketDto(),
    val access: LogStatsBucketDto = LogStatsBucketDto(),
)

@Serializable
data class AdminLogEntryDto(
    val timestamp: String? = null,
    val createdAt: String? = null,
    val level: String? = null,
    val category: String? = null,
    val message: String? = null,
    val action: String? = null,
    val userName: String? = null,
    val userId: String? = null,
    val details: String? = null,
    val errorMessage: String? = null,
    val stackTrace: String? = null,
    val pathname: String? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val targetId: String? = null,
)

@Serializable
data class AdminLogsResponse(
    val logs: List<AdminLogEntryDto> = emptyList(),
    val hasMore: Boolean = false,
    val page: Int = 0,
    val pageSize: Int = 50,
    val total: Int = 0,
)

@Serializable
data class MaintenanceRequest(
    val action: String,
    val table: String? = null,
)

@Serializable
data class BulkImportResponse(
    val message: String? = null,
    val customers: List<JsonObject> = emptyList(),
)

@Serializable
data class ExportRowsResponse(
    val customers: List<JsonObject> = emptyList(),
    val clusters: List<JsonObject> = emptyList(),
)

@Serializable
data class RestoreRequest(
    val data: JsonObject,
    val truncate: Boolean = false,
)

@Serializable
data class WipeRequest(
    val confirmCode: String,
)

@Serializable
data class ShareTokenResponse(
    val shareToken: String? = null,
)
