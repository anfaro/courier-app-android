package com.anfaro.courier.core.data.auth

import android.os.Build
import com.anfaro.courier.core.network.ApiConfig
import com.anfaro.courier.core.network.ApiException
import com.anfaro.courier.core.network.AuthApi
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
    private val apiConfig: ApiConfig,
) {
    val session: StateFlow<Session?> = sessionStore.session

    suspend fun login(
        identifier: String,
        password: String,
        serverUrlOverride: String? = null,
    ): Result<Unit> {
        if (identifier.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email/username and password are required"))
        }
        return try {
            val normalizedOverride = serverUrlOverride
                ?.takeIf { it.isNotBlank() }
                ?.let { ApiConfig.normalizeBaseUrl(it) }
            val response = authApi.login(
                identifier = identifier,
                password = password,
                serverUrlOverride = normalizedOverride,
                deviceName = Build.MODEL,
            )
            sessionStore.save(
                Session(
                    token = response.token,
                    baseUrl = normalizedOverride ?: apiConfig.defaultBaseUrl,
                    user = response.user.copy(
                        rate = response.user.rate ?: 1500,
                        targetSystem = response.user.targetSystem ?: true,
                        getGeocode = response.user.getGeocode ?: true,
                    ),
                    expiresAt = response.expiresAt,
                ),
            )
            Result.success(Unit)
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cannot reach server. Check your connection and server URL.", e))
        }
    }

    fun logout() {
        sessionStore.clear()
    }
}
