package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.OutboxStatus
import kotlinx.serialization.json.JsonObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OutboxWriter @Inject constructor(
    private val outboxDao: OutboxDao,
    private val syncScheduler: SyncScheduler,
) {
    suspend fun enqueue(
        type: String,
        entityId: String,
        payload: JsonObject,
        baseVersion: Int? = null,
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        outboxDao.upsert(
            OutboxMutationEntity(
                id = id,
                type = type,
                entityId = entityId,
                payloadJson = payload.toString(),
                baseVersion = baseVersion,
                status = OutboxStatus.PENDING,
                attempts = 0,
                lastError = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        syncScheduler.enqueueImmediate()
        return id
    }
}
