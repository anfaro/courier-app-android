package com.anfaro.courier.core.data.auth

import android.os.Build
import com.anfaro.courier.core.data.sync.LocalDataResetter
import com.anfaro.courier.core.data.sync.SyncScheduler
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.entity.ProfileEntity
import com.anfaro.courier.core.network.ApiConfig
import com.anfaro.courier.core.network.ApiException
import com.anfaro.courier.core.network.AuthApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
    private val apiConfig: ApiConfig,
    private val localDataResetter: LocalDataResetter,
    private val syncScheduler: SyncScheduler,
    private val profileDao: ProfileDao,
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
            // Never leak data from a previously signed-in account into the new one.
            localDataResetter.clearAll()
            val user = response.user.copy(
                rate = response.user.rate ?: 1500,
                targetSystem = response.user.targetSystem ?: true,
                getGeocode = response.user.getGeocode ?: true,
            )
            sessionStore.save(
                Session(
                    token = response.token,
                    baseUrl = normalizedOverride ?: apiConfig.defaultBaseUrl,
                    user = user,
                    expiresAt = response.expiresAt,
                ),
            )
            profileDao.upsert(
                ProfileEntity(
                    id = user.id,
                    name = user.name,
                    email = user.email,
                    role = user.role,
                    rate = user.rate ?: 1500,
                    targetSystem = user.targetSystem ?: true,
                    getGeocode = user.getGeocode ?: true,
                    serverVersion = 0,
                ),
            )
            syncScheduler.ensurePeriodic()
            syncScheduler.enqueueImmediate()
            Result.success(Unit)
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cannot reach server. Check your connection and server URL.", e))
        }
    }

    suspend fun logout() {
        val session = sessionStore.session.value
        syncScheduler.cancelAll()
        sessionStore.clear()
        localDataResetter.clearAll()
        if (session != null) {
            withTimeoutOrNull(3_000L) {
                runCatching { authApi.logout(session.token, session.baseUrl) }
            }
        }
    }
}
