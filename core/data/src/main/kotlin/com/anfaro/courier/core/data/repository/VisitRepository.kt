package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.VisitDao
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VisitRepository @Inject constructor(
    private val visitDao: VisitDao,
    private val customerDao: CustomerDao,
    private val sessionStore: SessionStore,
    private val outboxWriter: OutboxWriter,
) {
    fun observeVisits(customerId: String): Flow<List<CustomerVisitEntity>> =
        visitDao.observeForCustomer(customerId)

    fun observeAllVisits(): Flow<List<CustomerVisitEntity>> = visitDao.observeAll()

    fun observeActiveVisit(customerId: String): Flow<CustomerVisitEntity?> =
        visitDao.observeActiveForCustomer(customerId)

    suspend fun checkIn(customerId: String, notes: String?): Result<String> {
        val session = sessionStore.session.value
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val customer = customerDao.getById(customerId)
            ?: return Result.failure(IllegalStateException("Customer not found"))
        if (SystemCustomers.isSystemCustomer(customer)) {
            return Result.failure(IllegalStateException("System customers cannot be visited"))
        }
        if (visitDao.activeForCustomer(customerId) != null) {
            return Result.failure(IllegalStateException("An active visit already exists"))
        }
        return try {
            val now = System.currentTimeMillis()
            val visit = CustomerVisitEntity(
                id = IdGenerator.newId(),
                customerId = customerId,
                userId = session.user.id,
                userName = session.user.name,
                visitedAt = now,
                checkedOutAt = null,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                serverVersion = 0,
            )
            visitDao.upsert(visit)
            outboxWriter.enqueueUpsert(
                type = "customer_visit.upsert",
                entityId = visit.id,
                payload = MutationPayloads.customerVisit(visit),
                baseVersion = null,
            )
            Result.success(visit.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkOut(visitId: String): Result<Unit> {
        val existing = visitDao.getById(visitId)
            ?: return Result.failure(IllegalStateException("Visit not found"))
        if (existing.checkedOutAt != null) return Result.success(Unit)
        return try {
            val updated = existing.copy(checkedOutAt = System.currentTimeMillis())
            visitDao.upsert(updated)
            outboxWriter.enqueueUpsert(
                type = "customer_visit.upsert",
                entityId = updated.id,
                payload = MutationPayloads.customerVisit(updated),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
