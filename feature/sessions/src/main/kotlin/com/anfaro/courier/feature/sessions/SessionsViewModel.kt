package com.anfaro.courier.feature.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.PackageAssignment
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.util.cutoffPeriod
import com.anfaro.courier.core.data.util.shiftPeriod
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The cutoff period [offset] steps away from the period containing
 * [today] (0 = current, -1 = previous, ...). Forward steps clamp at
 * the current period — there is no future period to show.
 */
internal fun periodRangeForOffset(
    offset: Int,
    today: java.time.LocalDate = java.time.LocalDate.now(),
): Pair<java.time.LocalDate, java.time.LocalDate> {
    var range = cutoffPeriod(today)
    var remaining = offset.coerceAtMost(0)
    while (remaining < 0) {
        range = shiftPeriod(range.first, -1)
        remaining++
    }
    return range
}

data class IncomingSummary(
    val incoming: IncomingEntity,
    val totalPackages: Int,
    val deliveredPackages: Int,
    val returnedPackages: Int = 0,
    val rescheduledPackages: Int = 0,
    val pendingPackages: Int = 0,
    val deliveryCount: Int,
)

data class SessionCustomerRank(
    val customerId: String,
    val customerName: String,
    val customerAddress: String,
    val total: Int,
    val delivered: Int,
)

internal fun buildTopCustomers(
    deliveries: List<SessionDeliveryEntity>,
    customerById: Map<String, CustomerEntity>,
): List<SessionCustomerRank> {
    val kindById = SystemCustomers.kindById(customerById.values)
    return deliveries
        .filter { !SystemCustomers.isSystemId(it.customerId, kindById) }
        .groupBy { it.customerId }
        .mapNotNull { (customerId, customerDeliveries) ->
            val customer = customerById[customerId] ?: return@mapNotNull null
            val total = customerDeliveries.sumOf { it.packages.toIntOrNull() ?: 0 }
            if (total <= 1) return@mapNotNull null
            val delivered = customerDeliveries
                .filter { it.status == SessionRepository.STATUS_DELIVERED }
                .sumOf { it.packages.toIntOrNull() ?: 0 }
            SessionCustomerRank(
                customerId = customerId,
                customerName = customer.name,
                customerAddress = customer.address,
                total = total,
                delivered = delivered,
            )
        }
        .sortedWith(
            compareByDescending<SessionCustomerRank> { it.delivered }
                .thenByDescending { it.total },
        )
        .take(10)
}

data class DeliveryItem(
    val delivery: SessionDeliveryEntity,
    val customerName: String,
    val customerAddress: String,
)

/**
 * Delivery stack order for the incoming screen: deliveries grouped by
 * customer, groups ordered by their newest assignment ([createdAt]
 * max) descending so the most recently assigned customer sits on top,
 * rows within a group newest-first. Assignment time only — a status
 * change never reorders. Null [createdAt] sorts last; final tie-breaks
 * are by customer/delivery id so legacy same-timestamp batches stay
 * deterministic.
 */
internal fun groupDeliveriesForStack(
    deliveries: List<DeliveryItem>,
): List<List<DeliveryItem>> =
    deliveries
        .groupBy { it.delivery.customerId }
        .values
        .map { group ->
            group.sortedWith(
                compareByDescending<DeliveryItem> { it.delivery.createdAt ?: Long.MIN_VALUE }
                    .thenBy { it.delivery.id },
            )
        }
        .sortedWith(
            compareByDescending<List<DeliveryItem>> {
                it.first().delivery.createdAt ?: Long.MIN_VALUE
            }.thenBy { it.first().delivery.customerId },
        )

data class SessionDetailUiState(
    val session: SessionEntity? = null,
    val incomings: List<IncomingSummary> = emptyList(),
    val topCustomers: List<SessionCustomerRank> = emptyList(),
    val deliveriesByIncoming: Map<String, List<DeliveryItem>> = emptyMap(),
    val customers: List<CustomerEntity> = emptyList(),
)

data class SessionStatusCounts(
    val delivered: Int = 0,
    val returned: Int = 0,
    val rescheduled: Int = 0,
    val pending: Int = 0,
) {
    val total: Int get() = delivered + returned + rescheduled + pending

    fun fraction(count: Int): Float =
        if (total > 0) count.toFloat() / total.toFloat() else 0f

    operator fun plus(other: SessionStatusCounts): SessionStatusCounts = SessionStatusCounts(
        delivered = delivered + other.delivered,
        returned = returned + other.returned,
        rescheduled = rescheduled + other.rescheduled,
        pending = pending + other.pending,
    )
}

internal fun statusCountsOf(deliveries: List<SessionDeliveryEntity>): SessionStatusCounts {
    var delivered = 0
    var returned = 0
    var rescheduled = 0
    var pending = 0
    for (delivery in deliveries) {
        val packages = delivery.packages.toIntOrNull() ?: 0
        when (delivery.status) {
            SessionRepository.STATUS_DELIVERED -> delivered += packages
            SessionRepository.STATUS_RETURNED -> returned += packages
            SessionRepository.STATUS_RESCHEDULED -> rescheduled += packages
            else -> pending += packages
        }
    }
    return SessionStatusCounts(delivered, returned, rescheduled, pending)
}

data class SessionDayData(
    val date: java.time.LocalDate,
    val total: Int,
    val delivered: Int,
)

internal fun buildDayChartData(
    sessions: List<SessionEntity>,
    deliveries: List<SessionDeliveryEntity>,
    fillRange: Pair<java.time.LocalDate, java.time.LocalDate>? = null,
): List<SessionDayData> {
    val dateBySession = sessions.associate { it.id to it.date }
    val byDate = deliveries
        .filter { it.sessionId in dateBySession }
        .groupBy { dateBySession[it.sessionId]!! }
        .mapNotNull { (dateStr, dayDeliveries) ->
            val date = runCatching { java.time.LocalDate.parse(dateStr) }.getOrNull()
                ?: return@mapNotNull null
            date to SessionDayData(
                date = date,
                total = dayDeliveries.sumOf { it.packages.toIntOrNull() ?: 0 },
                delivered = dayDeliveries
                    .filter { it.status == SessionRepository.STATUS_DELIVERED }
                    .sumOf { it.packages.toIntOrNull() ?: 0 },
            )
        }
        .toMap()
    if (fillRange == null) {
        return byDate.values.sortedBy { it.date }
    }
    // Zero-fill every date in the selected period (up to today) so
    // no-session days stay visible as gaps instead of compressing
    // the axis. Future dates after today are not filled.
    val (start, end) = fillRange
    val last = minOf(end, java.time.LocalDate.now())
    if (last.isBefore(start)) return byDate.values.sortedBy { it.date }
    return generateSequence(start) { it.plusDays(1) }
        .takeWhile { !it.isAfter(last) }
        .map { date -> byDate[date] ?: SessionDayData(date, total = 0, delivered = 0) }
        .toList()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val customerRepository: CustomerRepository,
    sessionStore: SessionStore,
    private val syncRepository: SyncRepository,
) : ViewModel() {
    /** 0 = current cutoff period; negative = that many periods back. */
    val periodOffset = MutableStateFlow(0)

    /** Center-label toggle: bypasses period paging and shows every session. */
    val allPeriods = MutableStateFlow(false)

    /** Selected period range, or null in All mode. */
    val selectedPeriodRange: StateFlow<Pair<java.time.LocalDate, java.time.LocalDate>?> = combine(
        periodOffset,
        allPeriods,
    ) { offset, all ->
        if (all) null else periodRangeForOffset(offset)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = periodRangeForOffset(0),
    )

    /** Start of the earliest period that contains any session (bounds «). */
    val earliestPeriodStart: StateFlow<java.time.LocalDate?> =
        sessionRepository.observeSessions().map { all ->
            all.minByOrNull { it.date }?.let { session ->
                runCatching { java.time.LocalDate.parse(session.date) }.getOrNull()
            }?.let { cutoffPeriod(it).first }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val sessions: StateFlow<List<SessionEntity>> = combine(
        sessionRepository.observeSessions(),
        periodOffset,
        allPeriods,
    ) { all, offset, showAll ->
        if (showAll) {
            all
        } else {
            val (start, end) = periodRangeForOffset(offset)
            all.filter { it.date in start.toString()..end.toString() }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /**
     * Deliveries whose incoming row exists. Session-wide counts
     * (list/chart) must never include missing-incoming orphans, or they
     * diverge from the per-incoming detail screens.
     */
    private val visibleDeliveries = combine(
        sessionRepository.observeAllDeliveries(),
        sessionRepository.observeAllIncomings(),
    ) { deliveries, incomings ->
        val incomingIds = incomings.map { it.id }.toSet()
        deliveries.filter { it.incomingId in incomingIds }
    }

    val statusBySession: StateFlow<Map<String, SessionStatusCounts>> = combine(
        sessions,
        visibleDeliveries,
    ) { filteredSessions, deliveries ->
        val ids = filteredSessions.map { it.id }.toSet()
        deliveries
            .filter { it.sessionId in ids }
            .groupBy { it.sessionId }
            .mapValues { (_, sessionDeliveries) -> statusCountsOf(sessionDeliveries) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    val dayChartData: StateFlow<List<SessionDayData>> = combine(
        sessions,
        visibleDeliveries,
        selectedPeriodRange,
    ) { filteredSessions, deliveries, range ->
        buildDayChartData(filteredSessions, deliveries, fillRange = range)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /** Steps the period pager; forward clamps at the current period. */
    fun stepPeriod(direction: Int) {
        if (allPeriods.value) return
        periodOffset.value = (periodOffset.value + direction).coerceAtMost(0)
    }

    /** Center-label toggle between All sessions and the current period. */
    fun toggleAllPeriods() {
        allPeriods.value = !allPeriods.value
        if (!allPeriods.value) periodOffset.value = 0
    }

    val isSuperAdmin: StateFlow<Boolean> = sessionStore.session
        .map { it?.user?.role == "superadmin" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private val _selectedSessionId = MutableStateFlow<String?>(null)
    val selectedSessionId: StateFlow<String?> = _selectedSessionId.asStateFlow()

    private val _selectedIncomingId = MutableStateFlow<String?>(null)
    val selectedIncomingId: StateFlow<String?> = _selectedIncomingId.asStateFlow()

    private val customers: Flow<List<CustomerEntity>> =
        customerRepository.observeCustomers("", null)
            .map { list -> list.filterNot { SystemCustomers.isSystemCustomer(it) } }

    val sessionDetail: StateFlow<SessionDetailUiState> = _selectedSessionId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(SessionDetailUiState())
            } else {
                combine(
                    sessionRepository.observeSession(id),
                    sessionRepository.observeIncomings(id),
                    sessionRepository.observeDeliveries(id),
                    customers,
                    customerRepository.observeCustomersIncludingSystem(),
                ) { session, incomings, deliveries, customers, allCustomers ->
                    val customerById = allCustomers.associateBy { it.id }
                    val knownIncomingIds = incomings.map { it.id }.toSet()
                    val visible = deliveries.filter { it.incomingId in knownIncomingIds }
                    val deliveriesByIncoming = visible.groupBy { it.incomingId }
                    val summaries = incomings.map { incoming ->
                        val incomingDeliveries = deliveriesByIncoming[incoming.id].orEmpty()
                        val counts = statusCountsOf(incomingDeliveries)
                        IncomingSummary(
                            incoming = incoming,
                            totalPackages = counts.total,
                            deliveredPackages = counts.delivered,
                            returnedPackages = counts.returned,
                            rescheduledPackages = counts.rescheduled,
                            pendingPackages = counts.pending,
                            deliveryCount = incomingDeliveries.size,
                        )
                    }
                    val detailByDeliveryId = visible.associate { delivery ->
                        val customer = customerById[delivery.customerId]
                        delivery.id to DeliveryItem(
                            delivery = delivery,
                            customerName = customer?.name ?: delivery.customerId,
                            customerAddress = customer?.address.orEmpty(),
                        )
                    }
                    SessionDetailUiState(
                        session = session,
                        incomings = summaries,
                        topCustomers = buildTopCustomers(visible, customerById),
                        deliveriesByIncoming = deliveriesByIncoming.mapValues { (_, list) ->
                            list.mapNotNull { detailByDeliveryId[it.id] }
                        },
                        customers = customers,
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionDetailUiState(),
        )

    val isSyncing: StateFlow<Boolean> = syncRepository.state
        .map { it.isSyncing }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun refreshSync() {
        viewModelScope.launch { syncRepository.sync(forceRepair = true) }
    }

    fun openSession(id: String) {
        _selectedIncomingId.value = null
        _selectedSessionId.value = id
    }

    fun closeSession() {
        _selectedIncomingId.value = null
        _selectedSessionId.value = null
    }

    fun openIncoming(id: String) {
        _selectedIncomingId.value = id
    }

    fun closeIncoming() {
        _selectedIncomingId.value = null
    }

    fun createSession(date: String, onResult: (Result<String>) -> Unit) =
        launchResult(onResult) { sessionRepository.createSession(date) }

    /** Existing backfill totals keyed by (session date, system kind). */
    val backfillByDateKind: StateFlow<Map<Pair<String, String>, Int>> = combine(
        sessionRepository.observeSessions(),
        visibleDeliveries,
        customerRepository.observeCustomersIncludingSystem(),
    ) { sessions, deliveries, allCustomers ->
        val dateBySession = sessions.associate { it.id to it.date }
        val kindById = SystemCustomers.kindById(allCustomers)
        deliveries
            .filter { SystemCustomers.isSystemId(it.customerId, kindById) }
            .groupBy { (dateBySession[it.sessionId].orEmpty()) to (kindById[it.customerId].orEmpty()) }
            .mapValues { (_, rows) -> rows.sumOf { it.packages.toIntOrNull() ?: 0 } }
            .filterKeys { it.first.isNotBlank() && it.second.isNotBlank() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    fun backfillEntries(
        kind: String,
        entries: Map<String, Int>,
        onDone: (Int) -> Unit,
    ) {
        viewModelScope.launch {
            onDone(sessionRepository.backfillEntries(kind, entries))
        }
    }

    fun updateSessionDate(id: String, date: String, onResult: (Result<Unit>) -> Unit) =
        launchResult(onResult) { sessionRepository.updateSessionDate(id, date) }

    fun setFinalized(id: String, finalized: Boolean, onResult: (Result<Unit>) -> Unit) =
        launchResult(onResult) { sessionRepository.setFinalized(id, finalized) }

    fun deleteSession(id: String, onResult: (Result<Unit>) -> Unit) =
        launchResult(onResult) { sessionRepository.deleteSession(id) }

    fun addIncoming(
        sessionId: String,
        timeMillis: Long,
        assignments: List<PackageAssignment>,
        placeholderCount: Int = 0,
        onResult: (Result<String>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.addIncoming(sessionId, timeMillis, assignments, placeholderCount)
    }

    fun updatePlaceholderCount(
        deliveryId: String,
        count: Int,
        onResult: (Result<Unit>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.updatePlaceholderCount(deliveryId, count)
    }

    fun assignPlaceholder(
        placeholderDeliveryId: String,
        customerId: String,
        count: Int,
        targetStatus: String,
        onResult: (Result<Unit>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.assignFromPlaceholder(placeholderDeliveryId, customerId, count, targetStatus)
    }

    fun createQuickCustomer(
        name: String,
        phone: String,
        address: String,
        onResult: (Result<String>) -> Unit,
    ) = launchResult(onResult) {
        val now = System.currentTimeMillis()
        val entity = com.anfaro.courier.core.database.entity.CustomerEntity(
            id = com.anfaro.courier.core.data.util.IdGenerator.newId(),
            name = name.trim(),
            phoneNumber = phone.trim().ifBlank { null },
            address = address.trim(),
            createdAt = now,
            updatedAt = now,
        )
        customerRepository.save(entity, emptyList())
    }

    fun updateIncomingTime(
        incomingId: String,
        timeMillis: Long,
        onResult: (Result<Unit>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.updateIncomingTime(incomingId, timeMillis)
    }

    fun deleteIncoming(incomingId: String, onResult: (Result<Unit>) -> Unit) =
        launchResult(onResult) { sessionRepository.deleteIncoming(incomingId) }

    fun addDeliveries(
        incomingId: String,
        assignments: List<PackageAssignment>,
        onResult: (Result<List<String>>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.addDeliveries(incomingId, assignments)
    }

    fun updateDelivery(
        deliveryId: String,
        status: String,
        packages: Int,
        onResult: (Result<Unit>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.updateDelivery(deliveryId, status, packages)
    }

    fun splitDelivery(
        deliveryId: String,
        targetStatus: String,
        splitCount: Int,
        onResult: (Result<Unit>) -> Unit,
    ) = launchResult(onResult) {
        sessionRepository.splitDelivery(deliveryId, targetStatus, splitCount)
    }

    fun deleteDelivery(deliveryId: String, onResult: (Result<Unit>) -> Unit) =
        launchResult(onResult) { sessionRepository.deleteDelivery(deliveryId) }

    private fun <T> launchResult(
        onResult: (Result<T>) -> Unit,
        block: suspend () -> Result<T>,
    ) {
        viewModelScope.launch {
            onResult(block())
        }
    }

    private fun packagesOf(delivery: SessionDeliveryEntity): Int =
        delivery.packages.toIntOrNull() ?: 0
}
