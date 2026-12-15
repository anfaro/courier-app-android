package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val profileDao: ProfileDao,
    private val sessionStore: SessionStore,
    private val outboxWriter: OutboxWriter,
) {
    fun observeProfile(): Flow<ProfileEntity?> = profileDao.observe()

    suspend fun getProfile(): ProfileEntity? = profileDao.get()

    suspend fun saveProfile(
        name: String,
        rate: Int,
        targetSystem: Boolean,
        getGeocode: Boolean,
    ): Result<Unit> {
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Name is required"))
        }
        if (rate < 0) {
            return Result.failure(IllegalArgumentException("Rate cannot be negative"))
        }
        return try {
            val existing = profileDao.get()
            val session = sessionStore.session.value
            val base = existing ?: run {
                val userId = session?.user?.id
                    ?: return Result.failure(IllegalStateException("Not signed in"))
                ProfileEntity(
                    id = userId,
                    name = session.user.name,
                    email = session.user.email,
                    role = session.user.role,
                )
            }
            val finalEntity = base.copy(
                name = name.trim(),
                rate = rate,
                targetSystem = targetSystem,
                getGeocode = getGeocode,
            )
            profileDao.upsert(finalEntity)
            sessionStore.updateUserProfile(
                name = finalEntity.name,
                rate = finalEntity.rate,
                targetSystem = finalEntity.targetSystem,
                getGeocode = finalEntity.getGeocode,
            )
            outboxWriter.enqueueUpsert(
                type = "profile.upsert",
                entityId = finalEntity.id,
                payload = MutationPayloads.profile(
                    name = finalEntity.name,
                    rate = finalEntity.rate,
                    targetSystem = finalEntity.targetSystem,
                    getGeocode = finalEntity.getGeocode,
                ),
                baseVersion = finalEntity.serverVersion.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
