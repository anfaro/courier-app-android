package com.anfaro.courier.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
)
