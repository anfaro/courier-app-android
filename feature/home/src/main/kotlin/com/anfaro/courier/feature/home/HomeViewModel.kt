package com.anfaro.courier.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.AuthRepository
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.data.util.cutoffPeriod
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.dao.VisitDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class RecentVisitItem(
    val id: String,
    val customerName: String,
    val visitedAt: Long,
    val notes: String?,
)

data class TodayDeliveryItem(
    val deliveryId: String,
    val sessionId: String,
    val incomingId: String,
    val customerName: String,
    val customerAddress: String,
    val packages: Int,
    val status: String,
    val incomingTime: Long,
)

data class NextIncomingItem(
    val incomingId: String,
    val sessionId: String,
    val date: String,
    val timeMillis: Long,
    val delivered: Int,
    val total: Int,
)

data class HomeUiState(
    val userName: String = "",
    val role: String = "courier",
    val customerCount: Int = 0,
    val clusterCount: Int = 0,
    val visitCount: Int = 0,
    val sessionCount: Int = 0,
    val pendingChanges: Int = 0,
    val recentVisits: List<RecentVisitItem> = emptyList(),
    val earningsTotal: Long = 0,
    val earningsDelivered: Int = 0,
    val nextIncoming: NextIncomingItem? = null,
    val pendingDeliveries: List<TodayDeliveryItem> = emptyList(),
    val todayDelivered: Int = 0,
    val todayTotal: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    customerDao: CustomerDao,
    clusterDao: ClusterDao,
    visitDao: VisitDao,
    sessionDao: SessionDao,
    outboxDao: OutboxDao,
    private val sessionRepository: SessionRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {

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

    fun toggleDelivered(item: TodayDeliveryItem) {
        val target = if (item.status == SessionRepository.STATUS_DELIVERED) {
            SessionRepository.STATUS_PENDING
        } else {
            SessionRepository.STATUS_DELIVERED
        }
        viewModelScope.launch {
            sessionRepository.updateDelivery(item.deliveryId, target, item.packages)
        }
    }

    private val activityCounts = combine(
        visitDao.observeCount(),
        outboxDao.observePendingCount(),
    ) { visits, pending -> visits to pending }

    private val recentVisits = combine(
        visitDao.observeAll(),
        customerDao.observeAllOrdered(),
    ) { visits, customers ->
        val namesById = customers.associate { it.id to it.name }
        visits.take(5).map { visit ->
            RecentVisitItem(
                id = visit.id,
                customerName = namesById[visit.customerId] ?: visit.customerId,
                visitedAt = visit.visitedAt,
                notes = visit.notes,
            )
        }
    }

    private val earnings = combine(
        sessionDao.observeAll(),
        authRepository.session,
    ) { sessions, session ->
        val rate = session?.user?.rate ?: 1500
        val (start, end) = cutoffPeriod(LocalDate.now())
        val startText = start.toString()
        val endText = end.toString()
        val delivered = sessions
            .filter { it.date in startText..endText }
            .sumOf { it.deliveredPackages.toIntOrNull() ?: 0 }
        delivered to delivered.toLong() * rate
    }

    private data class TodayData(
        val nextIncoming: NextIncomingItem?,
        val pendingDeliveries: List<TodayDeliveryItem>,
        val todayDelivered: Int,
        val todayTotal: Int,
    )

    private val todayData = combine(
        sessionDao.observeAll(),
        sessionDao.observeAllIncomings(),
        sessionDao.observeAllDeliveries(),
        customerDao.observeAllOrdered(),
    ) { sessions, incomings, deliveries, customers ->
        val todayText = LocalDate.now(ZoneId.of("Asia/Jakarta")).toString()
        val sessionsById = sessions.associateBy { it.id }
        val todaySessionIds = sessions.filter { it.date == todayText }.map { it.id }.toSet()
        val todayIncomings = incomings.filter { it.sessionId in todaySessionIds }
        val incomingById = todayIncomings.associateBy { it.id }
        val todayDeliveries = deliveries.filter { it.incomingId in incomingById.keys }
        val customersById = customers.associateBy { it.id }

        val deliveriesByIncoming = todayDeliveries.groupBy { it.incomingId }
        val nextIncoming = todayIncomings
            .sortedBy { it.time }
            .firstOrNull { incoming ->
                deliveriesByIncoming[incoming.id].orEmpty()
                    .any { it.status == SessionRepository.STATUS_PENDING }
            }
            ?.let { incoming ->
                val incomingDeliveries = deliveriesByIncoming[incoming.id].orEmpty()
                NextIncomingItem(
                    incomingId = incoming.id,
                    sessionId = incoming.sessionId,
                    date = sessionsById[incoming.sessionId]?.date.orEmpty(),
                    timeMillis = incoming.time,
                    delivered = incomingDeliveries
                        .filter { it.status == SessionRepository.STATUS_DELIVERED }
                        .sumOf { it.packages.toIntOrNull() ?: 0 },
                    total = incomingDeliveries.sumOf { it.packages.toIntOrNull() ?: 0 },
                )
            }

        val pending = todayDeliveries
            .filter { it.status == SessionRepository.STATUS_PENDING }
            .sortedWith(
                compareBy<com.anfaro.courier.core.database.entity.SessionDeliveryEntity> {
                    incomingById[it.incomingId]?.time ?: Long.MAX_VALUE
                }.thenBy { it.createdAt ?: Long.MAX_VALUE },
            )
            .map { delivery ->
                val customer = customersById[delivery.customerId]
                TodayDeliveryItem(
                    deliveryId = delivery.id,
                    sessionId = delivery.sessionId,
                    incomingId = delivery.incomingId,
                    customerName = customer?.name ?: delivery.customerId,
                    customerAddress = customer?.address.orEmpty(),
                    packages = delivery.packages.toIntOrNull() ?: 1,
                    status = delivery.status,
                    incomingTime = incomingById[delivery.incomingId]?.time ?: 0L,
                )
            }

        TodayData(
            nextIncoming = nextIncoming,
            pendingDeliveries = pending,
            todayDelivered = todayDeliveries
                .filter { it.status == SessionRepository.STATUS_DELIVERED }
                .sumOf { it.packages.toIntOrNull() ?: 0 },
            todayTotal = todayDeliveries.sumOf { it.packages.toIntOrNull() ?: 0 },
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            authRepository.session,
            customerDao.observeCount(),
            clusterDao.observeCount(),
            sessionDao.observeCount(),
            activityCounts,
        ) { session, customers, clusters, sessions, activity ->
            HomeUiState(
                userName = session?.user?.name.orEmpty(),
                role = session?.user?.role ?: "courier",
                customerCount = customers,
                clusterCount = clusters,
                sessionCount = sessions,
                visitCount = activity.first,
                pendingChanges = activity.second,
            )
        },
        recentVisits,
        earnings,
        todayData,
    ) { base, recent, earningsData, today ->
        base.copy(
            recentVisits = recent,
            earningsDelivered = earningsData.first,
            earningsTotal = earningsData.second,
            nextIncoming = today.nextIncoming,
            pendingDeliveries = today.pendingDeliveries,
            todayDelivered = today.todayDelivered,
            todayTotal = today.todayTotal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}
