package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.VisitDao
import com.anfaro.courier.core.database.entity.CustomerClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepository @Inject constructor(
    private val customerDao: CustomerDao,
    private val clusterDao: ClusterDao,
    private val visitDao: VisitDao,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter,
) {
    fun observeCustomers(query: String, clusterId: String?): Flow<List<CustomerEntity>> {
        val pattern = "%${query.trim()}%"
        val source = when {
            !clusterId.isNullOrBlank() && query.isNotBlank() ->
                customerDao.observeByClusterSearch(clusterId, pattern)
            !clusterId.isNullOrBlank() -> customerDao.observeByCluster(clusterId)
            query.isNotBlank() -> customerDao.observeSearch(pattern)
            else -> customerDao.observeAllOrdered()
        }
        // System buckets (placeholder/backfill) are never customer-facing.
        return source.map { list -> list.filterNot { SystemCustomers.isSystemCustomer(it) } }
    }

    /** Unfiltered list (incl. system buckets) for name/kind resolution only. */
    fun observeCustomersIncludingSystem(): Flow<List<CustomerEntity>> =
        customerDao.observeAllOrdered()

    fun observeAllLinks(): Flow<List<CustomerClusterEntity>> = customerDao.observeAllLinks()

    fun observeCustomer(id: String): Flow<CustomerEntity?> = customerDao.observeById(id)

    suspend fun getCustomer(id: String): CustomerEntity? = customerDao.getById(id)

    suspend fun getClusterIdsForCustomer(customerId: String): List<String> =
        clusterDao.clusterIdsForCustomer(customerId)

    /**
     * Saves a customer locally and enqueues an idempotent `customer.upsert`
     * mutation. Pass an entity with a freshly generated id for new customers
     * (see [IdGenerator.newId]) or an existing entity to update it.
     */
    suspend fun save(customer: CustomerEntity, clusterIds: List<String>): Result<String> {
        if (customer.name.isBlank()) {
            return Result.failure(IllegalArgumentException("Customer name is required"))
        }
        if (customer.address.isBlank()) {
            return Result.failure(IllegalArgumentException("Address is required"))
        }
        return try {
            val existing = customerDao.getById(customer.id)
            val now = System.currentTimeMillis()
            val finalEntity = customer.copy(
                name = customer.name.trim(),
                address = customer.address.trim(),
                phoneNumber = customer.phoneNumber?.trim()?.takeIf { it.isNotEmpty() },
                landmark = customer.landmark?.trim()?.takeIf { it.isNotEmpty() },
                accessInfo = customer.accessInfo?.trim()?.takeIf { it.isNotEmpty() },
                notes = customer.notes?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt ?: customer.createdAt ?: now,
                updatedAt = now,
                serverVersion = existing?.serverVersion ?: customer.serverVersion,
            )
            customerDao.upsert(finalEntity)
            replaceLinks(finalEntity.id, clusterIds)
            outboxWriter.enqueueUpsert(
                type = "customer.upsert",
                entityId = finalEntity.id,
                payload = MutationPayloads.customer(finalEntity, clusterIds),
                baseVersion = finalEntity.serverVersion.takeIf { it > 0 },
            )
            Result.success(finalEntity.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun replaceLinks(customerId: String, clusterIds: List<String>) {
        val existingByCluster = clusterDao.linksForCustomer(customerId).associateBy { it.clusterId }
        val desired = clusterIds.filter { it.isNotBlank() }.distinct()
        clusterDao.deleteLinksForCustomer(customerId)
        if (desired.isNotEmpty()) {
            clusterDao.upsertLinks(
                desired.map { clusterId ->
                    existingByCluster[clusterId]
                        ?: CustomerClusterEntity(customerId = customerId, clusterId = clusterId)
                },
            )
        }
    }

    suspend fun delete(id: String): Result<Unit> {
        if (PlaceholderCustomer.isPlaceholder(id)) {
            return Result.failure(IllegalStateException("Placeholder customer cannot be deleted"))
        }
        customerDao.getById(id)?.let { existing ->
            if (SystemCustomers.isSystemCustomer(existing)) {
                return Result.failure(IllegalStateException("System customer cannot be deleted"))
            }
        }
        return try {
            val existing = customerDao.getById(id)
            val visitIds = visitDao.getForCustomer(id).map { it.id }
            customerDao.deleteById(id)
            clusterDao.deleteLinksForCustomer(id)
            visitDao.deleteForCustomer(id)
            outboxDao.deletePendingForEntities((listOf(id) + visitIds).distinct())
            outboxWriter.enqueue(
                type = "customer.delete",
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
