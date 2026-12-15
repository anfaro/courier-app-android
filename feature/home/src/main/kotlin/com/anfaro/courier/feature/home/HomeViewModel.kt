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
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "",
    val role: String = "courier",
    val customerCount: Int = 0,
    val clusterCount: Int = 0,
    val visitCount: Int = 0,
    val sessionCount: Int = 0,
    val pendingChanges: Int = 0,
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

    val uiState: StateFlow<HomeUiState> = combine(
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
