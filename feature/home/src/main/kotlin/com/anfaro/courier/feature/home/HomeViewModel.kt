package com.anfaro.courier.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.AuthRepository
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.dao.VisitDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RecentVisitItem(
    val id: String,
    val customerName: String,
    val visitedAt: Long,
    val notes: String?,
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
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    customerDao: CustomerDao,
    clusterDao: ClusterDao,
    visitDao: VisitDao,
    sessionDao: SessionDao,
    outboxDao: OutboxDao,
) : ViewModel() {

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
    ) { base, recent, earningsData ->
        base.copy(
            recentVisits = recent,
            earningsDelivered = earningsData.first,
            earningsTotal = earningsData.second,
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
