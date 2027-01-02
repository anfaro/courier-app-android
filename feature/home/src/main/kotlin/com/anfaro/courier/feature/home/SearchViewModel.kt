package com.anfaro.courier.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.AdminRepository
import com.anfaro.courier.core.data.repository.ClusterRepository
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import com.anfaro.courier.core.network.model.AdminUserDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class SearchTab { ALL, CUSTOMERS, CLUSTERS, SESSIONS, STAFF }

data class SearchUiState(
    val query: String = "",
    val tab: SearchTab = SearchTab.ALL,
    val customers: List<CustomerEntity> = emptyList(),
    val clusters: List<ClusterEntity> = emptyList(),
    val sessions: List<SessionEntity> = emptyList(),
    /** Live (delivered,total) per session id, missing-incoming rows excluded. */
    val sessionCounts: Map<String, Pair<Int, Int>> = emptyMap(),
    val staff: List<AdminUserDto> = emptyList(),
    val isSuperAdmin: Boolean = false,
) {
    val totalCount: Int
        get() = customers.size + clusters.size + sessions.size + staff.size
}

private data class SearchData(
    val clusters: List<ClusterEntity>,
    val sessions: List<SessionEntity>,
    val staff: List<AdminUserDto>,
    val isSuperAdmin: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    clusterRepository: ClusterRepository,
    sessionRepository: SessionRepository,
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val tabFlow = MutableStateFlow(SearchTab.ALL)
    private val staffFlow = MutableStateFlow<List<AdminUserDto>>(emptyList())
    private val isSuperAdminFlow = MutableStateFlow(false)

    private val searchData = combine(
        clusterRepository.observeClusters(),
        sessionRepository.observeSessions(),
        staffFlow,
        isSuperAdminFlow,
    ) { clustersWithCount, sessions, staff, isSuperAdmin ->
        SearchData(
            clusters = clustersWithCount.map { it.cluster },
            sessions = sessions,
            staff = staff,
            isSuperAdmin = isSuperAdmin,
        )
    }

    /** Live per-session (delivered,total) from delivery rows whose incoming exists. */
    private val sessionCounts = combine(
        sessionRepository.observeAllDeliveries(),
        sessionRepository.observeAllIncomings(),
    ) { deliveries, incomings ->
        val incomingIds = incomings.map { it.id }.toSet()
        deliveries
            .filter { it.incomingId in incomingIds }
            .groupBy { it.sessionId }
            .mapValues { (_, rows) ->
                val delivered = rows
                    .filter { it.status == SessionRepository.STATUS_DELIVERED }
                    .sumOf { it.packages.toIntOrNull() ?: 0 }
                delivered to rows.sumOf { it.packages.toIntOrNull() ?: 0 }
            }
    }

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        tabFlow,
        queryFlow.flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList()) else customerRepository.observeCustomers(query, null)
        },
        searchData,
        sessionCounts,
    ) { query, tab, customers, data, counts ->
        val q = query.trim().lowercase()
        SearchUiState(
            query = query,
            tab = tab,
            customers = if (tab == SearchTab.ALL || tab == SearchTab.CUSTOMERS) {
                customers.filterNot { SystemCustomers.isSystemCustomer(it) }.take(20)
            } else {
                emptyList()
            },
            clusters = if (tab == SearchTab.ALL || tab == SearchTab.CLUSTERS) {
                data.clusters
                    .filter { q.isEmpty() || it.name.lowercase().contains(q) }
                    .take(10)
            } else {
                emptyList()
            },
            sessions = if (tab == SearchTab.ALL || tab == SearchTab.SESSIONS) {
                if (q.isEmpty()) {
                    // Blank query: recent sessions for quick re-entry.
                    data.sessions.sortedByDescending { it.date }.take(5)
                } else {
                    data.sessions.filter {
                        it.date.contains(q) ||
                            it.id.lowercase().contains(q) ||
                            formatSearchDate(it.date).lowercase().contains(q)
                    }.take(10)
                }
            } else {
                emptyList()
            },
            sessionCounts = counts,
            staff = if (data.isSuperAdmin && (tab == SearchTab.ALL || tab == SearchTab.STAFF)) {
                data.staff.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
                }.take(10)
            } else {
                emptyList()
            },
            isSuperAdmin = data.isSuperAdmin,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    init {
        viewModelScope.launch {
            adminRepository.isSuperAdmin.collect { superAdmin ->
                isSuperAdminFlow.value = superAdmin
                if (superAdmin && staffFlow.value.isEmpty()) {
                    adminRepository.listUsers().onSuccess { staffFlow.value = it.users }
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun onTabChange(tab: SearchTab) {
        tabFlow.value = tab
    }
}

private fun formatSearchDate(date: String): String = runCatching {
    LocalDate.parse(date.take(10)).format(
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()),
    )
}.getOrDefault(date)
