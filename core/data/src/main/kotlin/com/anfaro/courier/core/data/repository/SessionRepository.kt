package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.CurrentLocationFetcher
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class PackageAssignment(
    val customerId: String,
    val packages: Int,
)

@Singleton
class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val customerDao: com.anfaro.courier.core.database.dao.CustomerDao,
    private val profileDao: com.anfaro.courier.core.database.dao.ProfileDao,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter,
    private val sessionStore: SessionStore,
) {
    fun observeSessions(): Flow<List<SessionEntity>> = sessionDao.observeAll()

    fun observeSession(id: String): Flow<SessionEntity?> = sessionDao.observeById(id)

    fun observeIncomings(sessionId: String): Flow<List<IncomingEntity>> =
        sessionDao.observeIncomingsForSession(sessionId)

    fun observeDeliveries(sessionId: String): Flow<List<SessionDeliveryEntity>> =
        sessionDao.observeDeliveriesForSession(sessionId)

    fun observeDeliveriesForCustomer(customerId: String): Flow<List<SessionDeliveryEntity>> =
        sessionDao.observeDeliveriesForCustomer(customerId)

    fun observeAllIncomings(): Flow<List<IncomingEntity>> = sessionDao.observeAllIncomings()

    fun observeAllDeliveries(): Flow<List<SessionDeliveryEntity>> = sessionDao.observeAllDeliveries()

    suspend fun getSession(id: String): SessionEntity? = sessionDao.getById(id)

    suspend fun getIncoming(id: String): IncomingEntity? = sessionDao.getIncomingById(id)

    suspend fun getDelivery(id: String): SessionDeliveryEntity? = sessionDao.getDeliveryById(id)

    suspend fun incomingsForSession(sessionId: String): List<IncomingEntity> =
        sessionDao.incomingsForSession(sessionId)

    suspend fun deliveriesForIncoming(incomingId: String): List<SessionDeliveryEntity> =
        sessionDao.deliveriesForIncoming(incomingId)

    suspend fun createSession(dateRaw: String): Result<String> {
        val date = dateRaw.trim()
        if (!isValidDate(date)) {
            return Result.failure(IllegalArgumentException("Date must be YYYY-MM-DD"))
        }
        val userId = sessionStore.session.value?.user?.id
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val now = System.currentTimeMillis()
            val entity = SessionEntity(
                id = IdGenerator.newId(),
                userId = userId,
                date = date,
                totalPackages = "0",
                deliveredPackages = "0",
                finalized = false,
                createdAt = now,
                updatedAt = now,
            )
            sessionDao.upsert(entity)
            outboxWriter.enqueueUpsert(
                type = "session.upsert",
                entityId = entity.id,
                payload = MutationPayloads.session(entity),
                baseVersion = null,
            )
            Result.success(entity.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSessionDate(id: String, dateRaw: String): Result<Unit> {
        val date = dateRaw.trim()
        if (!isValidDate(date)) {
            return Result.failure(IllegalArgumentException("Date must be YYYY-MM-DD"))
        }
        val existing = sessionDao.getById(id)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(existing)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        if (existing.date == date) return Result.success(Unit)
        return try {
            val updated = existing.copy(
                date = date,
                updatedAt = System.currentTimeMillis(),
                serverVersion = existing.serverVersion,
            )
            sessionDao.upsert(updated)
            outboxWriter.enqueueUpsert(
                type = "session.upsert",
                entityId = updated.id,
                payload = MutationPayloads.session(updated),
                // Server bumps session version on every delivery recalc, so a
                // carried baseVersion is stale by construction; the payload
                // carries only date/finalized (totals are server-derived).
                baseVersion = null,
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setFinalized(id: String, finalized: Boolean): Result<Unit> {
        val existing = sessionDao.getById(id)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (existing.finalized == finalized) return Result.success(Unit)
        if (existing.finalized && !finalized && !isSuperAdmin()) {
            return Result.failure(IllegalStateException("Only superadmin can unfinalize"))
        }
        return try {
            val updated = existing.copy(
                finalized = finalized,
                updatedAt = System.currentTimeMillis(),
                serverVersion = existing.serverVersion,
            )
            sessionDao.upsert(updated)
            outboxWriter.enqueueUpsert(
                type = "session.upsert",
                entityId = updated.id,
                payload = MutationPayloads.session(updated),
                baseVersion = null,
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSession(id: String): Result<Unit> {
        val existing = sessionDao.getById(id)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (existing.finalized && !isSuperAdmin()) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        return try {
            val incomingIds = sessionDao.incomingsForSession(id).map { it.id }
            val deliveryIds = sessionDao.deliveriesForSession(id).map { it.id }
            sessionDao.deleteDeliveriesForSession(id)
            sessionDao.deleteIncomingsForSession(id)
            sessionDao.deleteById(id)
            // Purge in ANY status: FAILED/CONFLICT delivery upserts for this
            // session would otherwise be reset by the repair pass and then
            // blocked forever (SESSION_NOT_FOUND) after the delete lands.
            outboxDao.deleteAllForEntities(
                (listOf(id) + incomingIds + deliveryIds).distinct(),
            )
            outboxWriter.enqueue(
                type = "session.delete",
                entityId = id,
                payload = MutationPayloads.deleteById(id),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Creates the singleton placeholder customer locally + in the outbox, once. */
    suspend fun ensurePlaceholderCustomer(): Result<Unit> {
        val existing = customerDao.getById(PlaceholderCustomer.ID)
        if (existing != null) {
            if (existing.address.isBlank() || existing.kind != SystemCustomers.PLACEHOLDER) {
                val now = System.currentTimeMillis()
                val repaired = existing.copy(
                    address = existing.address.ifBlank { PlaceholderCustomer.ADDRESS },
                    kind = SystemCustomers.PLACEHOLDER,
                    updatedAt = now,
                )
                customerDao.upsert(repaired)
                outboxWriter.enqueueUpsert(
                    type = "customer.upsert",
                    entityId = repaired.id,
                    payload = MutationPayloads.customer(repaired, emptyList()),
                    baseVersion = existing.serverVersion.takeIf { it > 0 },
                )
            }
            return Result.success(Unit)
        }
        return try {
            val entity = PlaceholderCustomer.entity(System.currentTimeMillis())
            customerDao.upsert(entity)
            outboxWriter.enqueueUpsert(
                type = "customer.upsert",
                entityId = entity.id,
                payload = MutationPayloads.customer(entity, emptyList()),
                baseVersion = null,
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addIncoming(
        sessionId: String,
        timeMillis: Long,
        assignments: List<PackageAssignment>,
        placeholderCount: Int = 0,
    ): Result<String> {
        if (timeMillis <= 0) {
            return Result.failure(IllegalArgumentException("Incoming time is required"))
        }
        if (placeholderCount < 0) {
            return Result.failure(IllegalArgumentException("Placeholder packages cannot be negative"))
        }
        if (assignments.isEmpty() && placeholderCount == 0) {
            return Result.failure(IllegalArgumentException("Add at least one customer or placeholder packages"))
        }
        if (assignments.any { it.customerId.isBlank() || it.packages < 1 }) {
            return Result.failure(IllegalArgumentException("Packages must be at least 1"))
        }
        val session = sessionDao.getById(sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        if (placeholderCount > 0) {
            val ensured = ensurePlaceholderCustomer()
            if (ensured.isFailure) {
                return Result.failure(ensured.exceptionOrNull() ?: IllegalStateException("Placeholder customer unavailable"))
            }
        }
        return try {
            val now = System.currentTimeMillis()
            val incomingId = IdGenerator.newId()
            val totalPackages = assignments.sumOf { it.packages } + placeholderCount
            val incoming = IncomingEntity(
                id = incomingId,
                sessionId = sessionId,
                time = timeMillis,
                packages = totalPackages.toString(),
                createdAt = now,
                serverVersion = 0,
            )
            sessionDao.upsertIncoming(incoming)
            outboxWriter.enqueueUpsert(
                type = "incoming.upsert",
                entityId = incomingId,
                payload = MutationPayloads.incoming(incoming),
                baseVersion = null,
            )
            // Index-offset timestamps: the whole batch shares one `now`
            // otherwise, making stack order within the batch arbitrary.
            val deliveries = assignments.mapIndexed { index, assignment ->
                SessionDeliveryEntity(
                    id = IdGenerator.newId(),
                    sessionId = sessionId,
                    incomingId = incomingId,
                    customerId = assignment.customerId,
                    packages = assignment.packages.toString(),
                    status = STATUS_PENDING,
                    createdAt = now + index,
                    serverVersion = 0,
                )
            }
            val allDeliveries = if (placeholderCount > 0) {
                deliveries + SessionDeliveryEntity(
                    id = IdGenerator.newId(),
                    sessionId = sessionId,
                    incomingId = incomingId,
                    customerId = PlaceholderCustomer.ID,
                    packages = placeholderCount.toString(),
                    status = STATUS_PENDING,
                    createdAt = now + assignments.size,
                    serverVersion = 0,
                )
            } else {
                deliveries
            }
            sessionDao.upsertDeliveries(allDeliveries)
            allDeliveries.forEach { delivery ->
                outboxWriter.enqueueUpsert(
                    type = "session_delivery.upsert",
                    entityId = delivery.id,
                    payload = MutationPayloads.sessionDelivery(delivery),
                    baseVersion = null,
                )
            }
            recalcSessionTotals(sessionId)
            Result.success(incomingId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateIncomingTime(id: String, timeMillis: Long): Result<Unit> {
        if (timeMillis <= 0) {
            return Result.failure(IllegalArgumentException("Incoming time is required"))
        }
        val existing = sessionDao.getIncomingById(id)
            ?: return Result.failure(IllegalStateException("Incoming not found"))
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        if (existing.time == timeMillis) return Result.success(Unit)
        return try {
            val updated = existing.copy(time = timeMillis)
            sessionDao.upsertIncoming(updated)
            outboxWriter.enqueueUpsert(
                type = "incoming.upsert",
                entityId = updated.id,
                payload = MutationPayloads.incoming(updated),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteIncoming(id: String): Result<Unit> {
        val existing = sessionDao.getIncomingById(id)
            ?: return Result.failure(IllegalStateException("Incoming not found"))
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        return try {
            val deliveryIds = sessionDao.deliveriesForIncoming(id).map { it.id }
            sessionDao.deleteDeliveriesForIncoming(id)
            sessionDao.deleteIncomingById(id)
            outboxDao.deletePendingForEntities((listOf(id) + deliveryIds).distinct())
            outboxWriter.enqueue(
                type = "incoming.delete",
                entityId = id,
                payload = MutationPayloads.deleteById(id),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            recalcSessionTotals(existing.sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addDeliveries(
        incomingId: String,
        assignments: List<PackageAssignment>,
    ): Result<List<String>> {
        if (assignments.isEmpty()) {
            return Result.failure(IllegalArgumentException("Add at least one customer"))
        }
        if (assignments.any { it.customerId.isBlank() || it.packages < 1 }) {
            return Result.failure(IllegalArgumentException("Packages must be at least 1"))
        }
        val incoming = sessionDao.getIncomingById(incomingId)
            ?: return Result.failure(IllegalStateException("Incoming not found"))
        val session = sessionDao.getById(incoming.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        return try {
            val now = System.currentTimeMillis()
            val deliveries = assignments.mapIndexed { index, assignment ->
                SessionDeliveryEntity(
                    id = IdGenerator.newId(),
                    sessionId = incoming.sessionId,
                    incomingId = incomingId,
                    customerId = assignment.customerId,
                    packages = assignment.packages.toString(),
                    status = STATUS_PENDING,
                    createdAt = now + index,
                    serverVersion = 0,
                )
            }
            sessionDao.upsertDeliveries(deliveries)
            deliveries.forEach { delivery ->
                outboxWriter.enqueueUpsert(
                    type = "session_delivery.upsert",
                    entityId = delivery.id,
                    payload = MutationPayloads.sessionDelivery(delivery),
                    baseVersion = null,
                )
            }
            syncIncomingPackages(incoming)
            recalcSessionTotals(incoming.sessionId)
            Result.success(deliveries.map { it.id })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDelivery(
        id: String,
        status: String,
        packages: Int,
    ): Result<Unit> {
        if (status !in ALLOWED_STATUSES) {
            return Result.failure(IllegalArgumentException("Invalid delivery status"))
        }
        if (packages < 1) {
            return Result.failure(IllegalArgumentException("Packages must be at least 1"))
        }
        val existing = sessionDao.getDeliveryById(id)
            ?: return Result.failure(IllegalStateException("Delivery not found"))
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        val packagesText = packages.toString()
        if (existing.status == status && existing.packages == packagesText) {
            return Result.success(Unit)
        }
        if (!canModifyDelivery(existing.status, status, existing.packages, packagesText)) {
            return Result.failure(IllegalStateException("Delivered or returned deliveries cannot be changed"))
        }
        return try {
            val updated = existing.copy(
                status = status,
                packages = packagesText,
                statusAt = resolveStatusAt(
                    existing.status, status, existing.statusAt, System.currentTimeMillis(),
                ),
            )
            sessionDao.upsertDelivery(updated)
            val geo = captureGeocodeFix(updated.customerId, status, existing.status)
            outboxWriter.enqueueUpsert(
                type = "session_delivery.upsert",
                entityId = updated.id,
                payload = MutationPayloads.sessionDelivery(updated, geo?.latitude, geo?.longitude, geo?.accuracyMeters),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            val incoming = sessionDao.getIncomingById(existing.incomingId)
            if (incoming != null) {
                syncIncomingPackages(incoming)
            }
            recalcSessionTotals(existing.sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Split [splitCount] packages out of a delivery into a new delivery with
     * [targetStatus]; the original keeps the remainder and its current status.
     * Mirrors the web SplitModal / server split behavior, done client-side so
     * it works offline (two upserts sync independently).
     */
    suspend fun splitDelivery(
        id: String,
        targetStatus: String,
        splitCount: Int,
    ): Result<Unit> {
        if (targetStatus !in ALLOWED_STATUSES) {
            return Result.failure(IllegalArgumentException("Invalid delivery status"))
        }
        val existing = sessionDao.getDeliveryById(id)
            ?: return Result.failure(IllegalStateException("Delivery not found"))
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        if (isTerminalStatus(existing.status) || targetStatus == existing.status) {
            return Result.failure(IllegalStateException("Delivered or returned deliveries cannot be changed"))
        }
        val currentPackages = existing.packages.toIntOrNull() ?: 1
        if (splitCount >= currentPackages) {
            return updateDelivery(id, targetStatus, currentPackages)
        }
        if (!isValidSplit(splitCount, currentPackages)) {
            return Result.failure(IllegalArgumentException("Split count must be between 1 and ${currentPackages - 1}"))
        }
        return try {
            val now = System.currentTimeMillis()
            val remainder = existing.copy(packages = (currentPackages - splitCount).toString())
            sessionDao.upsertDelivery(remainder)
            outboxWriter.enqueueUpsert(
                type = "session_delivery.upsert",
                entityId = remainder.id,
                payload = MutationPayloads.sessionDelivery(remainder),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            val split = SessionDeliveryEntity(
                id = IdGenerator.newId(),
                sessionId = existing.sessionId,
                incomingId = existing.incomingId,
                customerId = existing.customerId,
                packages = splitCount.toString(),
                status = targetStatus,
                statusAt = resolveStatusAt(existing.status, targetStatus, null, now),
                createdAt = now,
                serverVersion = 0,
            )
            sessionDao.upsertDelivery(split)
            val splitGeo = captureGeocodeFix(split.customerId, targetStatus, existing.status)
            outboxWriter.enqueueUpsert(
                type = "session_delivery.upsert",
                entityId = split.id,
                payload = MutationPayloads.sessionDelivery(split, splitGeo?.latitude, splitGeo?.longitude, splitGeo?.accuracyMeters),
                baseVersion = null,
            )
            recalcSessionTotals(existing.sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Assign [count] packages from a placeholder delivery to a real customer
     * with [targetStatus]. The placeholder row is decremented (or deleted
     * when fully assigned) and a new delivery row is created for the
     * customer — mirroring the split behavior, done client-side for offline use.
     */
    suspend fun assignFromPlaceholder(
        placeholderDeliveryId: String,
        customerId: String,
        count: Int,
        targetStatus: String,
    ): Result<Unit> {
        if (targetStatus !in ALLOWED_STATUSES) {
            return Result.failure(IllegalArgumentException("Invalid delivery status"))
        }
        if (PlaceholderCustomer.isPlaceholder(customerId)) {
            return Result.failure(IllegalArgumentException("Choose a real customer"))
        }
        customerDao.getById(customerId)?.let { target ->
            if (SystemCustomers.isSystemCustomer(target)) {
                return Result.failure(IllegalArgumentException("Choose a real customer"))
            }
        }
        val existing = sessionDao.getDeliveryById(placeholderDeliveryId)
            ?: return Result.failure(IllegalStateException("Delivery not found"))
        if (!PlaceholderCustomer.isPlaceholder(existing.customerId) || existing.status != STATUS_PENDING) {
            return Result.failure(IllegalStateException("Delivery is not an assignable placeholder"))
        }
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        val currentPackages = existing.packages.toIntOrNull() ?: 0
        if (!isValidAssignment(count, currentPackages)) {
            return Result.failure(IllegalArgumentException("Count must be between 1 and $currentPackages"))
        }
        customerDao.getById(customerId)
            ?: return Result.failure(IllegalStateException("Customer not found"))
        val incoming = sessionDao.getIncomingById(existing.incomingId)
            ?: return Result.failure(IllegalStateException("Incoming not found"))
        return try {
            val now = System.currentTimeMillis()
            val assignGeo = captureGeocodeFix(customerId, targetStatus, STATUS_PENDING)
            if (count >= currentPackages) {
                // Full consume: convert the placeholder row in place locally,
                // and tell the server to do the same atomically.
                val converted = existing.copy(
                    customerId = customerId,
                    status = targetStatus,
                    statusAt = resolveStatusAt(existing.status, targetStatus, existing.statusAt, now),
                    createdAt = now,
                )
                sessionDao.upsertDelivery(converted)
                outboxDao.deletePendingForEntity(existing.id)
                outboxWriter.enqueue(
                    type = "session_delivery.upsert",
                    entityId = existing.id,
                    payload = MutationPayloads.sessionDeliverySplit(
                        entity = existing,
                        splitCount = currentPackages,
                        createdAtMillis = now,
                        targetStatus = targetStatus,
                        targetCustomerId = customerId,
                        statusAtMillis = resolveStatusAt(existing.status, targetStatus, existing.statusAt, now),
                        latitude = assignGeo?.latitude,
                        longitude = assignGeo?.longitude,
                        locationAccuracy = assignGeo?.accuracyMeters,
                    ),
                    baseVersion = null,
                )
            } else {
                // Partial assign: local decrement + assigned row (offline),
                // but ONE atomic split mutation instead of two disconnected
                // force-writes that retries could interleave/corrupt.
                val remainder = existing.copy(packages = (currentPackages - count).toString())
                sessionDao.upsertDelivery(remainder)
                outboxDao.deletePendingForEntity(existing.id)
                val mutationId = outboxWriter.enqueue(
                    type = "session_delivery.upsert",
                    entityId = existing.id,
                    payload = MutationPayloads.sessionDeliverySplit(
                        entity = existing,
                        splitCount = count,
                        createdAtMillis = now,
                        targetStatus = targetStatus,
                        targetCustomerId = customerId,
                        statusAtMillis = resolveStatusAt(existing.status, targetStatus, existing.statusAt, now),
                        latitude = assignGeo?.latitude,
                        longitude = assignGeo?.longitude,
                        locationAccuracy = assignGeo?.accuracyMeters,
                    ),
                    baseVersion = null,
                )
                // Instant local row under the SAME deterministic id the
                // server will mint for this mutation's split row — push
                // confirmation (extra.splitDelivery) upserts this very row
                // instead of creating a twin, and a retried split converges
                // on it. Mirrors deterministicIdFromMutation (server).
                val assignedId = deterministicSplitId(mutationId)
                sessionDao.upsertDelivery(
                    SessionDeliveryEntity(
                        id = assignedId,
                        sessionId = existing.sessionId,
                        incomingId = existing.incomingId,
                        customerId = customerId,
                        packages = count.toString(),
                        status = targetStatus,
                        statusAt = resolveStatusAt(existing.status, targetStatus, null, now),
                        createdAt = now,
                        serverVersion = 0,
                    ),
                )
            }
            // No compensating incoming upsert: the server re-derives
            // incomings.packages atomically inside the split mutation.
            // (The old client-side recompute read local rows that didn't
            // include the split row yet and wrote back a wrong total.)
            recalcSessionTotals(existing.sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sets the remaining (unassigned) package count of a placeholder
     * delivery. Count 0 deletes the placeholder row. Assigned deliveries
     * are never touched.
     */
    suspend fun updatePlaceholderCount(id: String, count: Int): Result<Unit> {
        if (count < 0) {
            return Result.failure(IllegalArgumentException("Placeholder count cannot be negative"))
        }
        val existing = sessionDao.getDeliveryById(id)
            ?: return Result.failure(IllegalStateException("Delivery not found"))
        if (!PlaceholderCustomer.isPlaceholder(existing.customerId) ||
            existing.status != STATUS_PENDING
        ) {
            return Result.failure(IllegalStateException("Delivery is not an editable placeholder"))
        }
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        val current = existing.packages.toIntOrNull() ?: 0
        if (count == current) return Result.success(Unit)
        val incoming = sessionDao.getIncomingById(existing.incomingId)
            ?: return Result.failure(IllegalStateException("Incoming not found"))
        return try {
            if (count == 0) {
                sessionDao.deleteDeliveryById(existing.id)
                outboxDao.deletePendingForEntity(existing.id)
                outboxWriter.enqueue(
                    type = "session_delivery.delete",
                    entityId = existing.id,
                    payload = MutationPayloads.deleteById(existing.id),
                    baseVersion = null,
                )
            } else {
                val updated = existing.copy(packages = count.toString())
                sessionDao.upsertDelivery(updated)
                outboxWriter.enqueueUpsert(
                    type = "session_delivery.upsert",
                    entityId = updated.id,
                    payload = MutationPayloads.sessionDelivery(updated),
                    baseVersion = null,
                )
            }
            val total = sessionDao.deliveriesForIncoming(incoming.id)
                .sumOf { it.packages.toIntOrNull() ?: 0 }
            val updatedIncoming = incoming.copy(packages = total.toString())
            sessionDao.upsertIncoming(updatedIncoming)
            outboxDao.deletePendingForEntity(incoming.id)
            outboxWriter.enqueue(
                type = "incoming.upsert",
                entityId = incoming.id,
                payload = MutationPayloads.incoming(updatedIncoming),
                baseVersion = null,
            )
            recalcSessionTotals(existing.sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDelivery(id: String): Result<Unit> {
        val existing = sessionDao.getDeliveryById(id)
            ?: return Result.failure(IllegalStateException("Delivery not found"))
        val session = sessionDao.getById(existing.sessionId)
            ?: return Result.failure(IllegalStateException("Session not found"))
        if (!canEdit(session)) {
            return Result.failure(IllegalStateException("Session is finalized"))
        }
        if (isTerminalStatus(existing.status)) {
            return Result.failure(IllegalStateException("Delivered or returned deliveries cannot be changed"))
        }
        return try {
            val incoming = sessionDao.getIncomingById(existing.incomingId)
            sessionDao.deleteDeliveryById(id)
            outboxDao.deletePendingForEntities(listOf(id))
            outboxWriter.enqueue(
                type = "session_delivery.delete",
                entityId = id,
                payload = MutationPayloads.deleteById(id),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            recalcSessionTotals(existing.sessionId)
            if (incoming != null) {
                val remainingPackages = sessionDao.deliveriesForIncoming(incoming.id)
                    .sumOf { it.packages.toIntOrNull() ?: 0 }
                val updatedIncoming = incoming.copy(packages = remainingPackages.toString())
                sessionDao.upsertIncoming(updatedIncoming)
                // The server decrements incoming packages when it processes a
                // synced delivery delete and bumps the incoming version. Drop
                // any older pending incoming edit and append this compensating
                // full upsert after the delete, without baseVersion, so it
                // cannot conflict with that server-side version bump.
                outboxDao.deletePendingForEntity(incoming.id)
                outboxWriter.enqueue(
                    type = "incoming.upsert",
                    entityId = incoming.id,
                    payload = MutationPayloads.incoming(updatedIncoming),
                    baseVersion = null,
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncIncomingPackages(incoming: IncomingEntity) {
        val total = sessionDao.deliveriesForIncoming(incoming.id)
            .sumOf { it.packages.toIntOrNull() ?: 0 }
        val packagesText = total.toString()
        if (incoming.packages == packagesText) return
        val updated = incoming.copy(packages = packagesText)
        sessionDao.upsertIncoming(updated)
        outboxWriter.enqueueUpsert(
            type = "incoming.upsert",
            entityId = updated.id,
            payload = MutationPayloads.incoming(updated),
            baseVersion = incoming.serverVersion.takeIf { it > 0 },
        )
    }

    /** Ensures the system backfill customer for [kind] exists locally. */
    suspend fun ensureBackfillCustomer(kind: String): Result<com.anfaro.courier.core.database.entity.CustomerEntity> {
        if (kind !in SystemCustomers.BACKFILL_KINDS) {
            return Result.failure(IllegalArgumentException("Invalid backfill kind"))
        }
        customerDao.getFirstByKind(kind)?.let { return Result.success(it) }
        val (id, name) = when (kind) {
            SystemCustomers.BACKFILL_OUT_OF_AREA -> "BKOUT01" to "[ SCAN LUAR PULAU ]"
            SystemCustomers.BACKFILL_UNCLEAR -> "BKUNC01" to "GAK JELAS"
            else -> "BKFUNK1" to "[SCAN TIDAK DIKETAHUI]"
        }
        return try {
            val now = System.currentTimeMillis()
            val entity = com.anfaro.courier.core.database.entity.CustomerEntity(
                id = id,
                name = name,
                address = "Historical backfill packages",
                kind = kind,
                createdAt = now,
                updatedAt = now,
            )
            customerDao.upsert(entity)
            outboxWriter.enqueueUpsert(
                type = "customer.upsert",
                entityId = entity.id,
                payload = MutationPayloads.customer(entity, emptyList()),
                baseVersion = null,
            )
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Records one historical day: a session for [date] (created + finalized
     * when missing) with a single aggregated delivered backfill delivery of
     * [packages] against the system customer for [kind]. Re-running for a
     * date/kind that already has a backfill delivery updates its count in
     * place instead of duplicating. Intentionally bypasses the finalized
     * edit guard: this is the owner's own historical import path.
     */
    suspend fun backfillDay(date: String, kind: String, packages: Int): Result<String> {
        if (!isValidDate(date)) {
            return Result.failure(IllegalArgumentException("Date must be YYYY-MM-DD"))
        }
        if (packages < 1) {
            return Result.failure(IllegalArgumentException("Packages must be at least 1"))
        }
        val ensured = ensureBackfillCustomer(kind)
        val bucket = ensured.getOrElse { return Result.failure(it) }
        return try {
            val parsed = LocalDate.parse(date)
            val dayMillis = parsed.atStartOfDay(java.time.ZoneId.systemDefault())
                .plusHours(8).toInstant().toEpochMilli()
            val sessionId = sessionDao.getByDate(date)?.id
                ?: createSession(date).getOrElse { return Result.failure(it) }
            val existing = sessionDao.deliveriesForSession(sessionId)
                .firstOrNull { it.customerId == bucket.id }
            if (existing != null) {
                val updated = existing.copy(
                    packages = packages.toString(),
                    status = STATUS_DELIVERED,
                    statusAt = dayMillis,
                )
                sessionDao.upsertDelivery(updated)
                outboxWriter.enqueueUpsert(
                    type = "session_delivery.upsert",
                    entityId = updated.id,
                    payload = MutationPayloads.sessionDelivery(updated),
                    baseVersion = existing.serverVersion.takeIf { it > 0 },
                )
            } else {
                val now = System.currentTimeMillis()
                val incomingId = IdGenerator.newId()
                sessionDao.upsertIncoming(
                    IncomingEntity(
                        id = incomingId,
                        sessionId = sessionId,
                        time = dayMillis,
                        packages = packages.toString(),
                        createdAt = now,
                    ),
                )
                outboxWriter.enqueueUpsert(
                    type = "incoming.upsert",
                    entityId = incomingId,
                    payload = MutationPayloads.incoming(
                        sessionDao.getIncomingById(incomingId)!!,
                    ),
                    baseVersion = null,
                )
                val delivery = SessionDeliveryEntity(
                    id = IdGenerator.newId(),
                    sessionId = sessionId,
                    incomingId = incomingId,
                    customerId = bucket.id,
                    packages = packages.toString(),
                    status = STATUS_DELIVERED,
                    statusAt = dayMillis,
                    createdAt = dayMillis,
                )
                sessionDao.upsertDelivery(delivery)
                outboxWriter.enqueueUpsert(
                    type = "session_delivery.upsert",
                    entityId = delivery.id,
                    payload = MutationPayloads.sessionDelivery(delivery),
                    baseVersion = null,
                )
            }
            recalcSessionTotals(sessionId)
            setFinalized(sessionId, true)
            Result.success(sessionId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Applies [backfillDay] for each date -> packages entry; returns count saved. */
    suspend fun backfillEntries(
        kind: String,
        entries: Map<String, Int>,
    ): Int {
        var saved = 0
        for ((date, packages) in entries.toSortedMap()) {
            if (packages > 0 && backfillDay(date, kind, packages).isSuccess) saved++
        }
        return saved
    }

    private suspend fun recalcSessionTotals(sessionId: String) {
        val session = sessionDao.getById(sessionId) ?: return
        val deliveries = sessionDao.deliveriesForSession(sessionId)
        val total = deliveries.sumOf { it.packages.toIntOrNull() ?: 0 }
        val delivered = deliveries
            .filter { it.status == STATUS_DELIVERED }
            .sumOf { it.packages.toIntOrNull() ?: 0 }
        val totalText = total.toString()
        val deliveredText = delivered.toString()
        if (session.totalPackages != totalText || session.deliveredPackages != deliveredText) {
            sessionDao.upsert(
                session.copy(
                    totalPackages = totalText,
                    deliveredPackages = deliveredText,
                ),
            )
        }
    }


    /**
     * Best-effort auto-geocode: when a delivery is newly marked delivered,
     * the auto-geocode setting is on, and the customer has no pin yet,
     * capture the device location. On success the local customer row is
     * updated immediately (the server applies the same fix from the
     * payload and its version-bumped update arrives via pull).
     */
    private data class CapturedFix(val latitude: String, val longitude: String, val accuracyMeters: Int?)

    private suspend fun captureGeocodeFix(
        customerId: String,
        targetStatus: String,
        previousStatus: String,
    ): CapturedFix? {
        val customer = customerDao.getById(customerId) ?: return null
        if (SystemCustomers.isSystemCustomer(customer)) return null
        val hasPin = parseCoordinateOrNull(customer.latitude) != null &&
            parseCoordinateOrNull(customer.longitude) != null
        val geocodeEnabled = profileDao.get()?.getGeocode ?: true
        if (!shouldCaptureGeocode(
                targetStatus = targetStatus,
                previousStatus = previousStatus,
                geocodeEnabled = geocodeEnabled,
                hasPin = hasPin,
                existingAccuracy = customer.locationAccuracy,
                geocodeSource = customer.geocodeSource,
            )
        ) {
            return null
        }
        // Accuracy-aware fetch: keep listening until GPS converges
        // (≤100m) instead of accepting the first coarse network fix.
        val fix = CurrentLocationFetcher.fetchBest(
            context,
            timeoutMs = 20_000L,
            maxAccuracyMeters = AUTO_GEOCODE_MAX_ACCURACY_METERS,
        ).getOrNull() ?: return null
        val accuracy = fix.accuracyMeters?.toInt()
        if (!isAcceptableAutoFix(
                hasPin = hasPin,
                existingAccuracy = customer.locationAccuracy,
                geocodeSource = customer.geocodeSource,
                newAccuracy = accuracy,
            )
        ) {
            return null
        }
        val lat = String.format(java.util.Locale.US, "%.6f", fix.latitude)
        val lng = String.format(java.util.Locale.US, "%.6f", fix.longitude)
        customerDao.upsert(
            customer.copy(
                latitude = lat,
                longitude = lng,
                locationAccuracy = accuracy,
                geocodeSource = "auto",
            ),
        )
        return CapturedFix(lat, lng, accuracy)
    }

    private fun parseCoordinateOrNull(value: String?): Double? {
        val parsed = value?.trim()?.toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it != 0.0 }
    }

    private fun canEdit(session: SessionEntity): Boolean = !session.finalized

    private fun isSuperAdmin(): Boolean =
        sessionStore.session.value?.user?.role == "superadmin"

    private fun isValidDate(date: String): Boolean {
        if (!DATE_REGEX.matches(date)) return false
        return runCatching { LocalDate.parse(date) }.isSuccess
    }

    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_DELIVERED = "delivered"
        const val STATUS_RETURNED = "returned"
        const val STATUS_RESCHEDULED = "rescheduled"
        val ALLOWED_STATUSES = setOf(
            STATUS_PENDING,
            STATUS_DELIVERED,
            STATUS_RETURNED,
            STATUS_RESCHEDULED,
        )
        /** Delivered and returned are absolute/final: no further edits. */
        val TERMINAL_STATUSES = setOf(STATUS_DELIVERED, STATUS_RETURNED)

        fun isTerminalStatus(status: String): Boolean = status in TERMINAL_STATUSES

        fun canModifyDelivery(
            existingStatus: String,
            newStatus: String,
            existingPackages: String,
            newPackages: String,
        ): Boolean {
            if (existingStatus == newStatus && existingPackages == newPackages) return true
            return !isTerminalStatus(existingStatus)
        }

        /**
         * The statusAt stamp for a delivery entering [targetStatus] at
         * [now]: null while pending, preserved when the status is
         * unchanged (package-only edits), otherwise [now].
         */
        fun resolveStatusAt(
            previousStatus: String,
            targetStatus: String,
            previousStatusAt: Long?,
            now: Long,
        ): Long? = when {
            targetStatus == STATUS_PENDING -> null
            previousStatus == targetStatus -> previousStatusAt ?: now
            else -> now
        }

        /**
         * Mirrors the server's deterministicIdFromMutation(clientMutationId, "split"):
         * SHA-256 of "split:<id>", first 7 bytes mapped into the nanoid alphabet.
         */
        fun deterministicSplitId(clientMutationId: String): String {
            val hash = java.security.MessageDigest.getInstance("SHA-256")
                .digest("split:$clientMutationId".toByteArray(Charsets.UTF_8))
            val alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
            return buildString(7) {
                for (i in 0 until 7) {
                    append(alphabet[(hash[i].toInt() and 0xFF) % alphabet.length])
                }
            }
        }

        fun isValidSplit(splitCount: Int, currentPackages: Int): Boolean =
            splitCount >= 1 && splitCount < currentPackages

        fun isValidAssignment(count: Int, currentPackages: Int): Boolean =
            count >= 1 && count <= currentPackages

        /** Auto-geocode accepts only fixes at or below this accuracy (meters). */
        const val AUTO_GEOCODE_MAX_ACCURACY_METERS = 100f

        /**
         * Whether a new fix may replace the stored pin: always when there
         * is no pin; never over a manual pin; otherwise only when the new
         * fix is at least 3x more accurate than the stored one (or the
         * stored accuracy is unknown).
         */
        fun isAcceptableAutoFix(
            hasPin: Boolean,
            existingAccuracy: Int?,
            geocodeSource: String?,
            newAccuracy: Int?,
        ): Boolean {
            if (!hasPin) return true
            if (geocodeSource == "manual") return false
            if (newAccuracy == null) return false
            if (newAccuracy > AUTO_GEOCODE_MAX_ACCURACY_METERS) return false
            if (existingAccuracy == null) return true
            return existingAccuracy > AUTO_GEOCODE_MAX_ACCURACY_METERS ||
                newAccuracy * 3 < existingAccuracy
        }

        fun shouldCaptureGeocode(
            targetStatus: String,
            previousStatus: String,
            geocodeEnabled: Boolean,
            hasPin: Boolean,
            existingAccuracy: Int? = null,
            geocodeSource: String? = null,
        ): Boolean {
            if (targetStatus != STATUS_DELIVERED ||
                previousStatus == STATUS_DELIVERED ||
                !geocodeEnabled
            ) {
                return false
            }
            if (!hasPin) return true
            // Correction path: a poor/unknown auto pin may be replaced by
            // a clearly better fix; manual pins are never auto-captured.
            return geocodeSource != "manual" &&
                (existingAccuracy == null ||
                    existingAccuracy > AUTO_GEOCODE_MAX_ACCURACY_METERS)
        }
        private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
