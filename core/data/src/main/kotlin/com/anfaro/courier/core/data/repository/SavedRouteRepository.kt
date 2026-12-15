package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.SavedRouteDao
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavedRouteRepository @Inject constructor(
    private val savedRouteDao: SavedRouteDao,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter,
    private val sessionStore: SessionStore,
) {
    fun observeRoutes(): Flow<List<SavedRouteEntity>> = savedRouteDao.observeAll()

    fun customerIdsFor(route: SavedRouteEntity): List<String> = decodeCustomerIds(route.customerIdsJson)

    suspend fun saveRoute(
        name: String,
        customerIds: List<String>,
        startLat: String? = null,
        startLng: String? = null,
        endLat: String? = null,
        endLng: String? = null,
    ): Result<String> {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Route name is required"))
        }
        val distinctIds = customerIds.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one customer"))
        }
        val userId = sessionStore.session.value?.user?.id
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val entity = SavedRouteEntity(
                id = IdGenerator.newId(),
                userId = userId,
                name = trimmedName,
                customerIdsJson = JsonArray(distinctIds.map { JsonPrimitive(it) }).toString(),
                startLat = startLat?.trim()?.takeIf { it.isNotEmpty() },
                startLng = startLng?.trim()?.takeIf { it.isNotEmpty() },
                endLat = endLat?.trim()?.takeIf { it.isNotEmpty() },
                endLng = endLng?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = System.currentTimeMillis(),
                serverVersion = 0,
            )
            savedRouteDao.upsert(entity)
            outboxWriter.enqueueUpsert(
                type = "saved_route.upsert",
                entityId = entity.id,
                payload = MutationPayloads.savedRoute(entity, distinctIds),
                baseVersion = null,
            )
            Result.success(entity.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRoute(id: String): Result<Unit> {
        return try {
            val existing = savedRouteDao.getById(id)
            savedRouteDao.deleteById(id)
            outboxDao.deletePendingForEntity(id)
            outboxWriter.enqueue(
                type = "saved_route.delete",
                entityId = id,
                payload = MutationPayloads.deleteById(id),
                baseVersion = existing?.serverVersion?.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeCustomerIds(raw: String): List<String> {
        val array = runCatching {
            Json.parseToJsonElement(raw) as? JsonArray
        }.getOrNull() ?: return emptyList()
        return array.mapNotNull { element ->
            (element as? JsonPrimitive)?.takeIf { it.isString }?.content
        }
    }
}
