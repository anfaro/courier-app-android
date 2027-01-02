package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.data.auth.Session
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.repository.HousePhotoRepository
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.dao.SavedRouteDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.dao.SyncStateDao
import com.anfaro.courier.core.database.dao.VisitDao
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.OutboxStatus
import com.anfaro.courier.core.database.entity.SyncStateEntity
import com.anfaro.courier.core.network.ApiException
import com.anfaro.courier.core.network.SyncApi
import com.anfaro.courier.core.network.isConnectTimeoutFailure
import com.anfaro.courier.core.network.isTimeoutFailure
import com.anfaro.courier.core.network.isUnknownHostFailure
import com.anfaro.courier.core.network.model.PullChangeDto
import com.anfaro.courier.core.network.model.PushMutationDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject
import javax.inject.Singleton

enum class SyncPhase {
    IDLE,
    REPAIR,
    PHOTO_UPLOAD,
    PUSH,
    PULL,
}

data class SyncSummary(
    val pushed: Int = 0,
    val pulled: Int = 0,
    val cursor: Long = 0,
    val snapshotApplied: Boolean = false,
)

/**
 * True when a newer PENDING upsert for the same entity supersedes a
 * FAILED/CONFLICT item — the stale item should be dropped, not reset.
 */
internal fun isSupersededByPending(
    item: OutboxMutationEntity,
    pending: List<OutboxMutationEntity>,
): Boolean = pending.any { other ->
    other.id != item.id &&
        other.entityId == item.entityId &&
        other.type == item.type &&
        other.createdAt >= item.createdAt
}

/**
 * Whether a terminal FAILED/CONFLICT outbox item should be reset to
 * PENDING with baseVersion dropped:
 * - every `.upsert` (server resolves by id; client payload is the
 *   latest local state), including `incoming.upsert` (generic version
 *   conflicts re-run as an update with baseVersion dropped; the caller
 *   drops the item instead when the local incoming row is gone), and
 *   `customer.upsert`, whose caller may also heal a blank address;
 * - every `.delete` (a stale baseVersion must never strand a delete —
 *   the server treats a missing row as an already-applied delete);
 * - photo uploads (handled by their own retry budget).
 */
/**
 * Deliveries whose incoming row no longer exists locally. These are
 * orphans left behind when a pull-side incoming delete removed the row
 * without its deliveries: they inflated session-list/chart/earnings
 * counts (which sum by session) while detail screens (which sum per
 * incoming) excluded them, and their mutations could never apply
 * (INCOMING_NOT_FOUND forever).
 */
internal fun deliveriesWithMissingIncoming(
    deliveries: List<SessionDeliveryEntity>,
    incomingIds: Set<String>,
): List<SessionDeliveryEntity> = deliveries.filter { it.incomingId !in incomingIds }

internal fun repairableReset(item: OutboxMutationEntity): OutboxMutationEntity? {
    fun reset(it: OutboxMutationEntity): OutboxMutationEntity = it.copy(
        status = OutboxStatus.PENDING,
        attempts = 0,
        lastError = null,
        baseVersion = null,
    )
    return when {
        item.type == HousePhotoRepository.PHOTO_UPLOAD_TYPE -> reset(item)
        item.type == "customer.upsert" -> null // caller heals blank address first
        item.type == "incoming.upsert" -> reset(item)
        item.type.endsWith(".delete") -> reset(item)
        item.type.endsWith(".upsert") -> reset(item)
        else -> null
    }
}

/**
 * Parent session id for delivery/incoming mutations (payload first,
 * then the local row), or null for unrelated types. Pure counterpart
 * of the orphan check in [SyncEngine.isOrphanedByDeletedSession].
 */
internal fun orphanSessionId(
    type: String,
    payloadSessionId: String?,
    deliverySessionId: String?,
    incomingSessionId: String?,
): String? = when (type) {
    "session_delivery.upsert", "session_delivery.delete" -> payloadSessionId ?: deliverySessionId
    "incoming.upsert", "incoming.delete" -> payloadSessionId ?: incomingSessionId
    else -> null
}

/**
 * Local deliveries that exist only on-device and must be (re-)pushed:
 * `serverVersion == 0`, no queued mutation for their id (or derived
 * from a queued split mutation), and not already represented by a
 * synced twin row. Pairing is one-to-one per
 * (incoming, customer, status, packages): a synced row only "explains"
 * a candidate created no later than itself (the alpha.7 twin shape:
 * local row first, server split row applied afterwards), so a genuine
 * later repeat assignment to the same customer is still recovered.
 */
internal fun orphanDeliveriesToRecover(
    deliveries: List<com.anfaro.courier.core.database.entity.SessionDeliveryEntity>,
    queuedEntityIds: Set<String>,
    splitDerivedIds: Set<String>,
): List<com.anfaro.courier.core.database.entity.SessionDeliveryEntity> {
    val syncedPool = deliveries
        .filter { it.serverVersion > 0 }
        .sortedBy { it.createdAt ?: Long.MAX_VALUE }
        .toMutableList()
    val candidates = deliveries
        .filter {
            it.serverVersion == 0 &&
                it.id !in queuedEntityIds &&
                it.id !in splitDerivedIds
        }
        .sortedWith(compareBy({ it.createdAt ?: 0L }, { it.id }))
    val result = mutableListOf<com.anfaro.courier.core.database.entity.SessionDeliveryEntity>()
    for (candidate in candidates) {
        val candidateCreatedAt = candidate.createdAt ?: 0L
        val twinIndex = syncedPool.indexOfFirst { synced ->
            synced.incomingId == candidate.incomingId &&
                synced.customerId == candidate.customerId &&
                synced.status == candidate.status &&
                synced.packages == candidate.packages &&
                (synced.createdAt ?: Long.MAX_VALUE) >= candidateCreatedAt
        }
        if (twinIndex >= 0) {
            syncedPool.removeAt(twinIndex)
        } else {
            result += candidate
        }
    }
    return result
}

@Singleton
class SyncEngine @Inject constructor(
    private val sessionStore: SessionStore,
    private val syncApi: SyncApi,
    private val json: Json,
    private val profileDao: ProfileDao,
    private val customerDao: CustomerDao,
    private val clusterDao: ClusterDao,
    private val visitDao: VisitDao,
    private val sessionDao: SessionDao,
    private val savedRouteDao: SavedRouteDao,
    private val salaryDao: com.anfaro.courier.core.database.dao.SalaryDao,
    private val outboxDao: OutboxDao,
    private val syncStateDao: SyncStateDao,
    private val housePhotoRepository: HousePhotoRepository,
    private val outboxWriter: OutboxWriter,
) {
    private val syncMutex = Mutex()
    private val refreshMutex = Mutex()

    private val _phase = MutableStateFlow(SyncPhase.IDLE)
    val phase: StateFlow<SyncPhase> = _phase.asStateFlow()

    suspend fun sync(fullPull: Boolean = false, forceRepair: Boolean = false): SyncSummary = syncMutex.withLock {
        val initialSession = sessionStore.session.value
            ?: throw IllegalStateException("Not signed in")
        try {
            val pushed = pushOutbox(initialSession, forceRepair)
            val activeSession = sessionStore.session.value ?: initialSession
            val pulled = pullAll(activeSession, fullPull)
            recalcAllSessionTotalsLocally()
            syncStateDao.put(
                SyncStateEntity(KEY_LAST_SYNC_AT, System.currentTimeMillis().toString()),
            )
            SyncSummary(
                pushed = pushed,
                pulled = pulled.pulled,
                cursor = pulled.cursor,
                snapshotApplied = pulled.snapshotApplied,
            )
        } finally {
            _phase.value = SyncPhase.IDLE
        }
    }

    private suspend fun pushOutbox(initialSession: Session, forceRepair: Boolean = false): Int {
        _phase.value = SyncPhase.REPAIR
        repairKnownIssues(forceRepair)
        _phase.value = SyncPhase.PHOTO_UPLOAD
        var pushed = processPendingPhotoUploads()
        _phase.value = SyncPhase.PUSH
        val pending = outboxDao.pending()
            .filter { it.type != HousePhotoRepository.PHOTO_UPLOAD_TYPE }
        if (pending.isEmpty()) return pushed
        for (batch in pending.chunked(MAX_MUTATIONS_PER_PUSH)) {
            val session = sessionStore.session.value ?: initialSession
            val mutations = batch.map { it.toPushDto() }
            val response = try {
                runAuthorized(session) { activeSession ->
                    syncApi.push(
                        token = activeSession.token,
                        mutations = mutations,
                        baseUrl = activeSession.baseUrl,
                    )
                }
            } catch (e: Exception) {
                // Server applies mutations sequentially and records each
                // result in its idempotency ledger, so a timed-out batch
                // replays the applied prefix fast on immediate retry.
                // Classify by walking the cause chain (Ktor may wrap the
                // underlying OkHttp timeout); DNS failures already got
                // their one retry inside runAuthorized.
                val isTimeout = e.isTimeoutFailure()
                val isConnectTimeout = e.isConnectTimeoutFailure() || e.isUnknownHostFailure()
                if (isTimeout && !isConnectTimeout) {
                    runAuthorized(sessionStore.session.value ?: session) { activeSession ->
                        syncApi.push(
                            token = activeSession.token,
                            mutations = mutations,
                            baseUrl = activeSession.baseUrl,
                        )
                    }
                } else {
                    throw e
                }
            }
            val now = System.currentTimeMillis()
            for (result in response.results) {
                val mutation = batch.firstOrNull { it.id == result.clientMutationId } ?: continue
                val entity = result.entity ?: mutation.type.substringBefore(".")
                when (result.status) {
                    "applied" -> {
                        val data = result.data
                        if (data != null) {
                            applyEntityData(
                                entity = entity,
                                data = data,
                                fallbackId = result.entityId ?: mutation.entityId,
                            )
                        } else {
                            val version = result.version
                            if (version != null) {
                                updateServerVersion(
                                    entity = entity,
                                    entityId = result.entityId ?: mutation.entityId,
                                    version = version,
                                )
                            }
                        }
                        result.extra?.let { applyExtraEntities(it) }
                        outboxDao.deleteById(mutation.id)
                        pushed++
                    }
                    "conflict" -> {
                        val current = result.current
                        // Never resurrect a locally-deleted entity from a
                        // delete conflict's `current`: the repaired delete
                        // (baseVersion dropped) retries next sync and the
                        // server treats a missing row as already deleted.
                        if (current != null && !mutation.type.endsWith(".delete")) {
                            applyEntityData(
                                entity = entity,
                                data = current,
                                fallbackId = result.entityId ?: mutation.entityId,
                            )
                        }
                        outboxDao.upsert(
                            mutation.copy(
                                status = OutboxStatus.CONFLICT,
                                attempts = mutation.attempts + 1,
                                lastError = result.error ?: "Version conflict",
                                updatedAt = now,
                            ),
                        )
                    }
                    "rejected" -> {
                        outboxDao.upsert(
                            mutation.copy(
                                status = OutboxStatus.FAILED,
                                attempts = mutation.attempts + 1,
                                lastError = result.error ?: "Mutation rejected",
                                updatedAt = now,
                            ),
                        )
                    }
                    "blocked" -> {
                        outboxDao.upsert(
                            mutation.copy(
                                status = OutboxStatus.PENDING,
                                attempts = mutation.attempts + 1,
                                lastError = result.error ?: "Waiting for dependency",
                                updatedAt = now,
                            ),
                        )
                    }
                    else -> {
                        outboxDao.upsert(
                            mutation.copy(
                                status = OutboxStatus.FAILED,
                                attempts = mutation.attempts + 1,
                                lastError = "Unknown push status: ${result.status}",
                                updatedAt = now,
                            ),
                        )
                    }
                }
            }
        }
        return pushed
    }


    /**
     * Processes queued `photo.upload` items locally (cache-first staged
     * house photos), oldest first. Each success appends the hosted URL to
     * the customer (coalescing into its pending upsert). Stops at the
     * first failure so an offline device doesn't burn connect timeouts.
     */

    /**
     * Self-healing repair pass for known stuck-outbox failure modes, run at
     * the start of every push. Terminal FAILED/CONFLICT items matching a
     * known cause are patched and reset to PENDING (attempts cleared):
     * - customer.upsert with a blank address (payload + Room healed)
     * - incoming.upsert "already exists" conflicts (re-run as update)
     * - session.upsert conflicts (baseVersion dropped; payload is
     *   date/finalized only, totals are server-derived)
     * - session_delivery.upsert failures/conflicts (baseVersion dropped)
     * Pending customer.upsert items with a blank address are patched too,
     * before they can fail.
     */
    private suspend fun repairKnownIssues(forceRepair: Boolean = false) {
        val now = System.currentTimeMillis()
        val issues = runCatching { outboxDao.observeIssues().first() }.getOrDefault(emptyList())
        val pendingSnapshot = outboxDao.pending()
        for (item in pendingSnapshot) {
            if (isOrphanedByDeletedSession(item)) {
                outboxDao.deleteById(item.id)
            }
        }
        for (item in issues) {
            if (!forceRepair && now - item.updatedAt < REPAIR_COOLDOWN_MS) {
                // Recently failed (or just repaired): don't churn it back
                // into the queue every sync. Dedupe below still applies
                // after the cooldown window passes.
                continue
            }
            if (isSupersededByPending(item, pendingSnapshot)) {
                outboxDao.deleteById(item.id)
                continue
            }
            if (item.type == "incoming.upsert" &&
                sessionDao.getIncomingById(item.entityId) == null
            ) {
                // Incoming row was deleted (e.g. via pull): the stale
                // upsert can only conflict forever. Drop it; the orphan
                // sweep below cleans up any deliveries it parented.
                outboxDao.deleteById(item.id)
                continue
            }
            if (isOrphanedByDeletedSession(item)) {
                // Parent session was deleted locally (or via pull): the
                // server can only answer SESSION_NOT_FOUND forever.
                outboxDao.deleteById(item.id)
                continue
            }
            val repaired = repairIssueItem(item, now) ?: continue
            outboxDao.upsert(repaired)
        }
        purgeOrphanedDeliveries()
        recoverOrphanedDeliveries()
        val pendingCustomers = outboxDao.pending().filter { it.type == "customer.upsert" }
        for (item in pendingCustomers) {
            val payload = parsePayload(item) ?: continue
            if (payload.address.isNullOrBlank()) {
                val fixed = fixedAddressFor(item, payload)
                healPlaceholderRoom(fixed)
                outboxDao.upsert(
                    item.copy(
                        payloadJson = MutationPayloads.withStringField(payload.json, "address", fixed).toString(),
                        baseVersion = null,
                        updatedAt = now,
                    ),
                )
            }
        }
    }

    private data class ParsedPayload(val json: JsonObject, val address: String?)

    private fun parsePayload(item: OutboxMutationEntity): ParsedPayload? {
        val parsed = runCatching { json.parseToJsonElement(item.payloadJson).jsonObject }.getOrNull()
            ?: return null
        return ParsedPayload(parsed, parsed["address"]?.jsonPrimitive?.contentOrNull)
    }

    private fun fixedAddressFor(item: OutboxMutationEntity, payload: ParsedPayload): String {
        val id = payload.json["id"]?.jsonPrimitive?.contentOrNull ?: item.entityId
        return if (id == PlaceholderCustomer.ID) PlaceholderCustomer.ADDRESS else "Unknown address"
    }

    private suspend fun healPlaceholderRoom(fixedAddress: String) {
        val existing = customerDao.getById(PlaceholderCustomer.ID) ?: return
        if (existing.address.isBlank()) {
            customerDao.upsert(
                existing.copy(address = fixedAddress, updatedAt = System.currentTimeMillis()),
            )
        }
    }

    /**
     * True when a delivery/incoming mutation's parent session no longer
     * exists locally (deleted here or via pull). Such items can never be
     * applied server-side (SESSION_NOT_FOUND on every push) and must be
     * dropped instead of reset into another retry loop.
     */
    private suspend fun isOrphanedByDeletedSession(item: OutboxMutationEntity): Boolean {
        val payload = runCatching {
            json.parseToJsonElement(item.payloadJson).jsonObject
        }.getOrNull()
        val sessionId = orphanSessionId(
            type = item.type,
            payloadSessionId = payload?.get("sessionId")?.jsonPrimitive?.contentOrNull,
            deliverySessionId = sessionDao.getDeliveryById(item.entityId)?.sessionId,
            incomingSessionId = sessionDao.getIncomingById(item.entityId)?.sessionId,
        ) ?: return false
        return sessionDao.getById(sessionId) == null
    }

    /**
     * Deletes deliveries whose incoming row is missing locally (see
     * [deliveriesWithMissingIncoming]) plus every queued mutation for
     * them and for the missing incoming itself, then realigns stored
     * session totals. Also drops stale pending `incoming.upsert`
     * mutations whose incoming row is gone.
     */
    private suspend fun purgeOrphanedDeliveries() {
        val deliveries = runCatching { sessionDao.observeAllDeliveries().first() }
            .getOrDefault(emptyList())
        val incomingIds = runCatching { sessionDao.observeAllIncomings().first() }
            .getOrDefault(emptyList()).map { it.id }.toSet()
        val orphans = deliveriesWithMissingIncoming(deliveries, incomingIds)
        val staleIncomingMutations = outboxDao.pending().filter {
            it.type == "incoming.upsert" && it.entityId !in incomingIds
        }
        if (orphans.isEmpty() && staleIncomingMutations.isEmpty()) return
        if (orphans.isNotEmpty()) {
            orphans.forEach { sessionDao.deleteDeliveryById(it.id) }
            outboxDao.deleteAllForEntities(
                (orphans.map { it.id } + orphans.map { it.incomingId }).distinct(),
            )
            orphans.map { it.sessionId }.distinct().forEach { recalcStoredSessionTotals(it) }
        }
        staleIncomingMutations.forEach { outboxDao.deleteById(it.id) }
    }

    private suspend fun recalcStoredSessionTotals(sessionId: String) {
        val session = sessionDao.getById(sessionId) ?: return
        val rows = sessionDao.deliveriesForSession(sessionId)
        val total = rows.sumOf { it.packages.toIntOrNull() ?: 0 }
        val delivered = rows
            .filter { it.status == SessionRepository.STATUS_DELIVERED }
            .sumOf { it.packages.toIntOrNull() ?: 0 }
        if (total.toString() != session.totalPackages ||
            delivered.toString() != session.deliveredPackages
        ) {
            sessionDao.upsert(
                session.copy(
                    totalPackages = total.toString(),
                    deliveredPackages = delivered.toString(),
                ),
            )
        }
    }

    /**
     * Self-heal for deliveries that exist only locally (their split
     * mutation was lost during the sync outages — server has no row,
     * local Room does). Re-enqueues an idempotent create for each such
     * orphan (server inserts under the row's existing id), then aligns
     * the placeholder remainder and the incoming total with local rows.
     * Skips twins of already-synced rows and rows of deleted/finalized
     * sessions. Nothing is ever deleted here.
     */
    private suspend fun recoverOrphanedDeliveries() {
        val deliveries = runCatching { sessionDao.observeAllDeliveries().first() }
            .getOrDefault(emptyList())
        if (deliveries.isEmpty()) return
        val queued = mutableSetOf<String>()
        val splitDerivedIds = mutableSetOf<String>()
        for (item in outboxDao.pending()) {
            queued += item.entityId
            if (item.type == "session_delivery.upsert" &&
                item.payloadJson.contains("splitCount")
            ) {
                // Deterministic id this split will mint server-side.
                runCatching { splitDerivedIds += SessionRepository.deterministicSplitId(item.id) }
            }
        }
        // Issue items for these entities also count as queued (they will
        // be retried by repair); only PENDING snapshot above is not enough.
        runCatching { outboxDao.observeIssues().first() }.getOrDefault(emptyList()).forEach {
            queued += it.entityId
        }
        val orphans = orphanDeliveriesToRecover(deliveries, queued, splitDerivedIds)
        if (orphans.isEmpty()) return

        val touchedIncomings = linkedSetOf<String>()
        for (orphan in orphans) {
            val session = sessionDao.getById(orphan.sessionId) ?: continue
            if (session.finalized) continue
            val incoming = sessionDao.getIncomingById(orphan.incomingId) ?: continue
            outboxWriter.enqueueUpsert(
                type = "session_delivery.upsert",
                entityId = orphan.id,
                payload = MutationPayloads.sessionDelivery(orphan),
                baseVersion = null,
            )
            touchedIncomings += orphan.incomingId

            // Keep the server placeholder remainder aligned with local rows
            // (only when no split/decrement for it is already queued).
            val placeholder = sessionDao.deliveriesForIncoming(incoming.id)
                .firstOrNull { it.customerId == PlaceholderCustomer.ID }
            if (placeholder != null) {
                val placeholderQueued = outboxDao.getPendingForEntity(placeholder.id) != null ||
                    outboxDao.getAnyForEntity(placeholder.id)?.status == OutboxStatus.PENDING
                if (!placeholderQueued) {
                    outboxWriter.enqueueUpsert(
                        type = "session_delivery.upsert",
                        entityId = placeholder.id,
                        payload = MutationPayloads.sessionDelivery(placeholder),
                        baseVersion = null,
                    )
                }
            }
        }
        // Align incoming totals with complete local rows, after the creates.
        for (incomingId in touchedIncomings) {
            val incoming = sessionDao.getIncomingById(incomingId) ?: continue
            val total = sessionDao.deliveriesForIncoming(incomingId)
                .sumOf { it.packages.toIntOrNull() ?: 0 }
            if (total.toString() != incoming.packages) {
                val updated = incoming.copy(packages = total.toString())
                sessionDao.upsertIncoming(updated)
                outboxWriter.enqueueUpsert(
                    type = "incoming.upsert",
                    entityId = updated.id,
                    payload = MutationPayloads.incoming(updated),
                    baseVersion = null,
                )
            }
        }
    }

    private suspend fun repairIssueItem(item: OutboxMutationEntity, now: Long): OutboxMutationEntity? {
        fun reset(it: OutboxMutationEntity): OutboxMutationEntity = it.copy(
            status = OutboxStatus.PENDING,
            attempts = 0,
            lastError = null,
            updatedAt = now,
        )
        if (item.type == "customer.upsert") {
            val payload = parsePayload(item) ?: return null
            var repaired = item.copy(baseVersion = null)
            if (payload.address.isNullOrBlank()) {
                val fixed = fixedAddressFor(item, payload)
                healPlaceholderRoom(fixed)
                repaired = repaired.copy(
                    payloadJson = MutationPayloads.withStringField(payload.json, "address", fixed).toString(),
                )
            }
            return reset(repaired)
        }
        return repairableReset(item)?.let { reset(it) }
    }

    private fun isPermanentPhotoFailure(error: Throwable): Boolean = when (error) {
        is ApiException -> error.statusCode in 400..499 &&
            error.statusCode != 401 && error.statusCode != 429
        is IllegalArgumentException, is IllegalStateException -> true
        else -> false
    }

    private suspend fun processPendingPhotoUploads(): Int {
        val items = outboxDao.pending()
            .filter { it.type == HousePhotoRepository.PHOTO_UPLOAD_TYPE }
        if (items.isEmpty()) return 0
        var processed = 0
        val startedAt = System.currentTimeMillis()
        val now = startedAt
        for (item in items) {
            if (processed >= MAX_PHOTO_UPLOADS_PER_RUN ||
                System.currentTimeMillis() - startedAt > PHOTO_UPLOAD_BUDGET_MS
            ) {
                break
            }
            val payload = runCatching {
                json.parseToJsonElement(item.payloadJson).jsonObject
            }.getOrNull()
            val customerId = payload?.get("customerId")?.jsonPrimitive?.contentOrNull
            val fileName = payload?.get("fileName")?.jsonPrimitive?.contentOrNull ?: item.entityId
            if (customerId == null) {
                outboxDao.deleteById(item.id)
                continue
            }
            if (!housePhotoRepository.stagedFileExists(fileName)) {
                outboxDao.upsert(
                    item.copy(
                        status = OutboxStatus.FAILED,
                        attempts = item.attempts + 1,
                        lastError = "Staged photo file missing",
                        updatedAt = now,
                    ),
                )
                continue
            }
            val session = sessionStore.session.value
            if (session == null) return processed
            val uploadResult = runCatching {
                runAuthorized(session) { active ->
                    housePhotoRepository.uploadStagedFile(fileName, active.token, active.baseUrl)
                        .getOrThrow()
                }
            }
            val result = uploadResult.fold(
                onSuccess = { url ->
                    housePhotoRepository.appendUploadedPhoto(customerId, url)
                        .map { url }
                },
                onFailure = { Result.failure(it) },
            )
            result.fold(
                onSuccess = {
                    housePhotoRepository.deleteStagedFile(fileName)
                    outboxDao.deleteById(item.id)
                    processed++
                },
                onFailure = { error ->
                    val newAttempts = item.attempts + 1
                    val permanent = isPermanentPhotoFailure(error) ||
                        newAttempts >= MAX_PHOTO_ATTEMPTS
                    outboxDao.upsert(
                        item.copy(
                            status = if (permanent) OutboxStatus.FAILED else item.status,
                            attempts = newAttempts,
                            lastError = error.message ?: "Photo upload failed",
                            updatedAt = now,
                        ),
                    )
                    if (!permanent) {
                        // Transient (network/timeout/5xx/401): stop this run;
                        // remaining photos wait for the next sync.
                        return processed
                    }
                    // Permanent: item is now visible in Issues; move on to
                    // the next photo instead of blocking the queue forever.
                },
            )
        }
        return processed
    }

    /**
     * Recomputes every session's stored totals from local delivery rows.
     * Heals drift caused by delivery upserts/deletes applied without a
     * following session change (e.g. cascade deletes, interrupted syncs).
     * Local-only: totals are server-derived and re-synced via pull.
     */
    private suspend fun recalcAllSessionTotalsLocally() {
        val sessions = runCatching { sessionDao.observeAll().first() }.getOrDefault(emptyList())
        for (session in sessions) {
            val deliveries = sessionDao.deliveriesForSession(session.id)
            val total = deliveries.sumOf { it.packages.toIntOrNull() ?: 0 }
            val delivered = deliveries
                .filter { it.status == "delivered" }
                .sumOf { it.packages.toIntOrNull() ?: 0 }
            if (session.totalPackages != total.toString() ||
                session.deliveredPackages != delivered.toString()
            ) {
                sessionDao.upsert(
                    session.copy(
                        totalPackages = total.toString(),
                        deliveredPackages = delivered.toString(),
                    ),
                )
            }
        }
    }

    private suspend fun pullAll(initialSession: Session, fullPull: Boolean): PullOutcome {
        _phase.value = SyncPhase.PULL
        var requestCursor = if (fullPull) {
            0L
        } else {
            syncStateDao.get(KEY_CURSOR)?.toLongOrNull() ?: 0L
        }
        var requestFull = fullPull
        var pulled = 0
        var snapshotApplied = false
        var lastCursor = requestCursor
        var pages = 0

        while (pages < MAX_PULL_PAGES) {
            val session = sessionStore.session.value ?: initialSession
            val response = runAuthorized(session) { activeSession ->
                syncApi.pull(
                    token = activeSession.token,
                    baseUrl = activeSession.baseUrl,
                    cursor = requestCursor,
                    limit = PULL_LIMIT,
                    full = requestFull,
                )
            }
            if (response.mode == "snapshot") {
                clearLocalEntities()
                snapshotApplied = true
            }
            for (change in response.changes) {
                applyPullChange(change)
                pulled++
            }
            lastCursor = response.cursor
            syncStateDao.put(
                SyncStateEntity(KEY_CURSOR, response.cursor.toString()),
            )
            requestCursor = response.cursor
            requestFull = false
            pages++
            if (!response.hasMore) break
        }

        return PullOutcome(
            pulled = pulled,
            cursor = lastCursor,
            snapshotApplied = snapshotApplied,
        )
    }

    private suspend fun applyPullChange(change: PullChangeDto) {
        if (change.op == "delete") {
            deleteLocalEntity(
                entity = change.entity,
                entityId = change.entityId,
                data = change.data,
            )
            return
        }
        val data = change.data ?: return
        applyEntityData(
            entity = change.entity,
            data = data,
            fallbackId = change.entityId,
        )
    }

/**
     * Version guard for pulled entities: a stale event (seq order is not
     * the same as version order across retries/conflicts) must never
     * overwrite a newer local row. Local optimistic writes carry
     * serverVersion 0 until pushed; a pulled payload with version 0 is
     * only applied when we have nothing newer.
     */
    private suspend fun shouldApplyVersion(entity: String, entityId: String, incomingVersion: Int): Boolean {
        val localVersion = when (entity) {
            "session" -> sessionDao.getById(entityId)?.serverVersion
            "incoming" -> sessionDao.getIncomingById(entityId)?.serverVersion
            "session_delivery" -> sessionDao.getDeliveryById(entityId)?.serverVersion
            else -> null
        } ?: return true
        return incomingVersion > localVersion
    }

    private suspend fun applyEntityData(
        entity: String?,
        data: JsonObject,
        fallbackId: String? = null,
    ) {
        if (data.booleanOrNull("deleted") == true) {
            val id = data.stringOrNull("id") ?: fallbackId ?: ""
            deleteLocalEntity(entity = entity, entityId = id, data = data)
            return
        }
        when (entity) {
            "customer" -> customerFromJson(data)?.let { parsed ->
                val existing = customerDao.getById(parsed.id)
                val merged = existing?.let { mergeCustomerPayload(it, parsed, data) } ?: parsed
                customerDao.upsert(merged)
            }
            "cluster" -> clusterFromJson(data)?.let { clusterDao.upsert(it) }
            "customer_cluster" -> customerClusterFromJson(data, fallbackId)?.let {
                clusterDao.upsertLinks(listOf(it))
            }
            "customer_visit" -> customerVisitFromJson(data)?.let { visitDao.upsert(it) }
            "session" -> sessionFromJson(data)?.let { parsed ->
                if (shouldApplyVersion("session", parsed.id, parsed.serverVersion)) {
                    sessionDao.upsert(parsed)
                }
            }
            "incoming" -> incomingFromJson(data)?.let { parsed ->
                if (shouldApplyVersion("incoming", parsed.id, parsed.serverVersion)) {
                    sessionDao.upsertIncoming(parsed)
                }
            }
            "session_delivery" -> sessionDeliveryFromJson(data)?.let { parsed ->
                if (shouldApplyVersion("session_delivery", parsed.id, parsed.serverVersion)) {
                    sessionDao.upsertDelivery(parsed)
                }
            }
            "saved_route" -> savedRouteFromJson(data)?.let { savedRouteDao.upsert(it) }
            "salary_payout" -> salaryPayoutFromJson(data)?.let { salaryDao.upsertPayout(it) }
            "salary_adjustment" -> salaryAdjustmentFromJson(data)?.let { salaryDao.upsertAdjustment(it) }
            "expense" -> expenseFromJson(data)?.let { salaryDao.upsertExpense(it) }
            "profile" -> profileFromJson(data)?.let { profile ->
                profileDao.upsert(profile)
                sessionStore.updateUserProfile(
                    name = profile.name,
                    rate = profile.rate,
                    targetSystem = profile.targetSystem,
                    getGeocode = profile.getGeocode,
                )
            }
        }
    }

    private suspend fun applyExtraEntities(extra: JsonObject) {
        val partialCustomer = extra["customer"] as? JsonObject
        if (partialCustomer != null) {
            if (partialCustomer.stringOrNull("name") == null &&
                partialCustomer.stringOrNull("id") == null
            ) {
                applyCustomerGeoUpdate(partialCustomer)
            } else {
                applyEntityData(entity = "customer", data = partialCustomer)
            }
        }
        listOf(
            "session" to "session",
            "incoming" to "incoming",
            "session_delivery" to "session_delivery",
            "splitDelivery" to "session_delivery",
            "customer_visit" to "customer_visit",
            "cluster" to "cluster",
            "customer_cluster" to "customer_cluster",
            "saved_route" to "saved_route",
            "profile" to "profile",
        ).forEach { (key, entity) ->
            val value = extra[key] as? JsonObject ?: return@forEach
            applyEntityData(entity = entity, data = value)
        }
    }

    private suspend fun applyCustomerGeoUpdate(obj: JsonObject) {
        val customerId = obj.stringOrNull("customerId") ?: obj.stringOrNull("id") ?: return
        val existing = customerDao.getById(customerId) ?: return
        customerDao.upsert(
            existing.copy(
                latitude = obj.stringOrNull("latitude") ?: existing.latitude,
                longitude = obj.stringOrNull("longitude") ?: existing.longitude,
                serverVersion = obj.intOrNull("version") ?: existing.serverVersion,
            ),
        )
    }

    private suspend fun deleteLocalEntity(
        entity: String?,
        entityId: String?,
        data: JsonObject?,
    ) {
        when (entity) {
            "customer_cluster" -> {
                val fallback = entityId?.split(":").orEmpty()
                val customerId = data?.stringOrNull("customerId") ?: fallback.getOrNull(0)
                val clusterId = data?.stringOrNull("clusterId") ?: fallback.getOrNull(1)
                if (customerId != null && clusterId != null) {
                    clusterDao.deleteLink(customerId, clusterId)
                }
                return
            }
            "profile" -> return
        }
        val id = data?.stringOrNull("id") ?: entityId ?: return
        when (entity) {
            "customer" -> {
                customerDao.deleteById(id)
                clusterDao.deleteLinksForCustomer(id)
                visitDao.deleteForCustomer(id)
            }
            "cluster" -> {
                clusterDao.deleteById(id)
                clusterDao.deleteLinksForCluster(id)
            }
            "customer_visit" -> visitDao.deleteById(id)
            "session" -> {
                val incomingIds = sessionDao.incomingsForSession(id).map { it.id }
                val deliveryIds = sessionDao.deliveriesForSession(id).map { it.id }
                sessionDao.deleteDeliveriesForSession(id)
                sessionDao.deleteIncomingsForSession(id)
                sessionDao.deleteById(id)
                outboxDao.deleteAllForEntities(
                    (listOf(id) + incomingIds + deliveryIds).distinct(),
                )
            }
            "incoming" -> {
                // Cascade like the server and like local deleteIncoming:
                // leaving deliveries behind orphans them (missing-incoming
                // rows counted by session-wide totals but invisible in
                // per-incoming detail, with mutations stuck forever).
                val deliveryIds = sessionDao.deliveriesForIncoming(id).map { it.id }
                sessionDao.deleteDeliveriesForIncoming(id)
                sessionDao.deleteIncomingById(id)
                outboxDao.deleteAllForEntities((listOf(id) + deliveryIds).distinct())
            }
            "session_delivery" -> sessionDao.deleteDeliveryById(id)
            "saved_route" -> savedRouteDao.deleteById(id)
            "salary_payout" -> salaryDao.deletePayout(id)
            "salary_adjustment" -> salaryDao.deleteAdjustment(id)
            "expense" -> salaryDao.deleteExpense(id)
        }
    }

    private suspend fun updateServerVersion(entity: String?, entityId: String, version: Int) {
        when (entity) {
            "customer" -> customerDao.getById(entityId)?.let {
                customerDao.upsert(it.copy(serverVersion = version))
            }
            "cluster" -> clusterDao.getById(entityId)?.let {
                clusterDao.upsert(it.copy(serverVersion = version))
            }
            "customer_cluster" -> {
                val parts = entityId.split(":")
                if (parts.size == 2) {
                    clusterDao.getLink(parts[0], parts[1])?.let {
                        clusterDao.upsertLinks(listOf(it.copy(serverVersion = version)))
                    }
                }
            }
            "customer_visit" -> visitDao.getById(entityId)?.let {
                visitDao.upsert(it.copy(serverVersion = version))
            }
            "session" -> sessionDao.getById(entityId)?.let {
                sessionDao.upsert(it.copy(serverVersion = version))
            }
            "incoming" -> sessionDao.getIncomingById(entityId)?.let {
                sessionDao.upsertIncoming(it.copy(serverVersion = version))
            }
            "session_delivery" -> sessionDao.getDeliveryById(entityId)?.let {
                sessionDao.upsertDelivery(it.copy(serverVersion = version))
            }
            "saved_route" -> savedRouteDao.getById(entityId)?.let {
                savedRouteDao.upsert(it.copy(serverVersion = version))
            }
            "salary_payout" -> salaryDao.getPayoutById(entityId)?.let {
                salaryDao.upsertPayout(it.copy(serverVersion = version))
            }
            "profile" -> profileDao.get()?.let {
                profileDao.upsert(it.copy(serverVersion = version))
            }
        }
    }

    private suspend fun clearLocalEntities() {
        sessionDao.clearDeliveries()
        sessionDao.clearIncomings()
        sessionDao.clear()
        savedRouteDao.clear()
        visitDao.clear()
        clusterDao.clearLinks()
        clusterDao.clear()
        customerDao.clear()
        profileDao.clear()
        salaryDao.clearPayouts()
        salaryDao.clearAdjustments()
        salaryDao.clearExpenses()
    }

    private fun OutboxMutationEntity.toPushDto(): PushMutationDto {
        val payload = runCatching {
            json.parseToJsonElement(payloadJson) as? JsonObject
        }.getOrNull() ?: buildJsonObject { }
        return PushMutationDto(
            clientMutationId = id,
            type = type,
            entityId = entityId,
            payload = payload,
            baseVersion = baseVersion?.takeIf { it >= 1 },
        )
    }

    private suspend fun <T> runAuthorized(session: Session, call: suspend (Session) -> T): T {
        val current = sessionStore.session.value ?: session
        return try {
            try {
                call(current)
            } catch (dnsError: Exception) {
                // A fresh-client diagnostic can succeed while the shared
                // Ktor client hits a transient resolver/network-selection
                // failure (common right after Wi-Fi/mobile switches).
                // UnknownHost means the request never reached the server,
                // so one delayed retry is safe for reads and for pushes
                // protected by the server idempotency ledger.
                if (!dnsError.isUnknownHostFailure()) throw dnsError
                delay(DNS_RETRY_DELAY_MS)
                call(sessionStore.session.value ?: current)
            }
        } catch (e: ApiException) {
            if (e.statusCode != 401) throw e
            val refreshedSession = refreshMutex.withLock {
                val latest = sessionStore.session.value ?: current
                if (latest.token != current.token) {
                    // Another caller already refreshed; reuse that session.
                    latest
                } else {
                    val refreshed = try {
                        syncApi.refresh(token = latest.token, baseUrl = latest.baseUrl)
                    } catch (refreshError: ApiException) {
                        if ((refreshError.statusCode == 401 || refreshError.statusCode == 403) &&
                            sessionStore.session.value?.token == latest.token
                        ) {
                            sessionStore.clear()
                        }
                        throw e
                    }
                    val mergedUser = latest.user.copy(
                        name = refreshed.user.name.ifBlank { latest.user.name },
                        email = refreshed.user.email.ifBlank { latest.user.email },
                        role = refreshed.user.role.ifBlank { latest.user.role },
                        rate = refreshed.user.rate ?: latest.user.rate,
                        targetSystem = refreshed.user.targetSystem ?: latest.user.targetSystem,
                        getGeocode = refreshed.user.getGeocode ?: latest.user.getGeocode,
                    )
                    val newSession = latest.copy(
                        token = refreshed.token,
                        user = mergedUser,
                        expiresAt = refreshed.expiresAt ?: latest.expiresAt,
                    )
                    sessionStore.save(newSession)
                    newSession
                }
            }
            try {
                call(refreshedSession)
            } catch (retryError: ApiException) {
                if (retryError.statusCode == 401 &&
                    sessionStore.session.value?.token == refreshedSession.token
                ) {
                    sessionStore.clear()
                }
                throw retryError
            }
        }
    }

    private data class PullOutcome(
        val pulled: Int,
        val cursor: Long,
        val snapshotApplied: Boolean,
    )

    companion object {
        const val KEY_CURSOR = "cursor"
        const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val MAX_MUTATIONS_PER_PUSH = 10
        private const val PULL_LIMIT = 300
        private const val MAX_PULL_PAGES = 200
        private const val REPAIR_COOLDOWN_MS = 3_600_000L
        private const val MAX_PHOTO_UPLOADS_PER_RUN = 3
        private const val PHOTO_UPLOAD_BUDGET_MS = 60_000L
        private const val MAX_PHOTO_ATTEMPTS = 5
        private const val DNS_RETRY_DELAY_MS = 750L
    }
}
