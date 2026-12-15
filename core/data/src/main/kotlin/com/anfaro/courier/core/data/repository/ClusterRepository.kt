package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.ClusterWithCount
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.entity.ClusterEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClusterRepository @Inject constructor(
    private val clusterDao: ClusterDao,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter,
) {
    fun observeClusters(): Flow<List<ClusterWithCount>> = clusterDao.observeAllWithCount()

    suspend fun getCluster(id: String): ClusterEntity? = clusterDao.getById(id)

    suspend fun save(
        id: String?,
        name: String,
        notes: String?,
    ): Result<String> {
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Cluster name is required"))
        }
        return try {
            val existing = id?.takeIf { it.isNotBlank() }?.let { clusterDao.getById(it) }
            val finalId = existing?.id ?: id?.takeIf { it.isNotBlank() } ?: IdGenerator.newId()
            val now = System.currentTimeMillis()
            val finalEntity = existing?.copy(
                name = name.trim(),
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                updatedAt = now,
            ) ?: ClusterEntity(
                id = finalId,
                name = name.trim(),
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = now,
                updatedAt = now,
                serverVersion = 0,
            )
            clusterDao.upsert(finalEntity)
            outboxWriter.enqueueUpsert(
                type = "cluster.upsert",
                entityId = finalId,
                payload = MutationPayloads.cluster(finalEntity),
                baseVersion = finalEntity.serverVersion.takeIf { it > 0 },
            )
            Result.success(finalId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun delete(id: String): Result<Unit> {
        return try {
            val existing = clusterDao.getById(id)
            clusterDao.deleteById(id)
            clusterDao.deleteLinksForCluster(id)
            outboxDao.deletePendingForEntities(listOf(id))
            outboxWriter.enqueue(
                type = "cluster.delete",
                entityId = id,
                payload = MutationPayloads.deleteById(id),
                baseVersion = existing?.serverVersion?.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
