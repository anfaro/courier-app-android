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

    /**
     * Enqueues an upsert while coalescing edits into an already pending upsert
     * for the same entity. Updating in place preserves the original insertion
     * order (and clientMutationId) so dependency ordering such as
     * session -> incoming -> delivery stays intact while offline.
     */
    suspend fun enqueueUpsert(
        type: String,
        entityId: String,
        payload: JsonObject,
        baseVersion: Int? = null,
    ): String {
        val pending = outboxDao.getPendingForEntity(entityId)
        if (pending != null && pending.type.endsWith(".upsert")) {
            outboxDao.updatePending(
                id = pending.id,
                type = type,
                payloadJson = payload.toString(),
                baseVersion = baseVersion,
                updatedAt = System.currentTimeMillis(),
            )
            syncScheduler.enqueueImmediate()
            return pending.id
        }
        return enqueue(type = type, entityId = entityId, payload = payload, baseVersion = baseVersion)
    }
}
