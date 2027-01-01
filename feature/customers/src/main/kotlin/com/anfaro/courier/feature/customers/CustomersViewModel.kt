package com.anfaro.courier.feature.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.repository.ClusterRepository
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.HousePhotoRepository
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.data.repository.VisitRepository
import com.anfaro.courier.core.data.sync.housePhotoUrls
import com.anfaro.courier.core.data.sync.housePhotoUrlsJson
import com.anfaro.courier.core.network.SyncApi
import com.anfaro.courier.core.data.util.IdGenerator
import com.anfaro.courier.core.data.util.LocationPickStore
import com.anfaro.courier.core.data.util.StagedPhotos
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerListItem(
    val customer: CustomerEntity,
    val clusterNames: List<String>,
    val visited: Boolean = false,
    val visitCount: Int = 0,
)

enum class CustomerQuickFilter { ALL, HAS_PIN, NO_PIN, VISITED }

enum class CustomerSort { NEWEST, OLDEST, RECENT_VISIT, OLDEST_VISIT, MOST_VISITED, LEAST_VISITED }

data class VisitStats(
    val count: Int = 0,
    val latestVisitedAt: Long? = null,
)

data class CustomersUiState(
    val query: String = "",
    val selectedClusterId: String? = null,
    val clusters: List<ClusterEntity> = emptyList(),
    val clusterCounts: Map<String, Int> = emptyMap(),
    val customers: List<CustomerListItem> = emptyList(),
    val totalCount: Int = 0,
    val pinnedCount: Int = 0,
    val visitedCount: Int = 0,
    val quickFilter: CustomerQuickFilter = CustomerQuickFilter.ALL,
    val sort: CustomerSort = CustomerSort.NEWEST,
)

internal fun hasPin(customer: CustomerEntity): Boolean {
    val lat = customer.latitude?.trim()?.toDoubleOrNull() ?: return false
    val lng = customer.longitude?.trim()?.toDoubleOrNull() ?: return false
    return lat.isFinite() && lng.isFinite() && lat != 0.0 && lng != 0.0
}

internal fun applyCustomerListOptions(
    items: List<CustomerListItem>,
    quickFilter: CustomerQuickFilter,
    sort: CustomerSort,
    visitStats: Map<String, VisitStats>,
): List<CustomerListItem> {
    val filtered = items.filter { item ->
        when (quickFilter) {
            CustomerQuickFilter.ALL -> true
            CustomerQuickFilter.HAS_PIN -> hasPin(item.customer)
            CustomerQuickFilter.NO_PIN -> !hasPin(item.customer)
            CustomerQuickFilter.VISITED -> (visitStats[item.customer.id]?.count ?: 0) > 0
        }
    }
    fun latest(item: CustomerListItem): Long? = visitStats[item.customer.id]?.latestVisitedAt
    fun count(item: CustomerListItem): Int = visitStats[item.customer.id]?.count ?: 0
    return when (sort) {
        CustomerSort.NEWEST -> filtered.sortedWith(
            compareByDescending<CustomerListItem> { it.customer.createdAt ?: Long.MIN_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
        CustomerSort.OLDEST -> filtered.sortedWith(
            compareBy<CustomerListItem> { it.customer.createdAt ?: Long.MAX_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
        CustomerSort.RECENT_VISIT -> filtered.sortedWith(
            compareByDescending<CustomerListItem> { latest(it) ?: Long.MIN_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
        CustomerSort.OLDEST_VISIT -> filtered.sortedWith(
            compareBy<CustomerListItem> { latest(it) ?: Long.MIN_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
        CustomerSort.MOST_VISITED -> filtered.sortedWith(
            compareByDescending<CustomerListItem> { count(it) }
                .thenByDescending { latest(it) ?: Long.MIN_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
        CustomerSort.LEAST_VISITED -> filtered.sortedWith(
            compareBy<CustomerListItem> { count(it) }
                .thenBy { latest(it) ?: Long.MAX_VALUE }
                .thenBy { it.customer.name.lowercase() },
        )
    }
}

data class SessionHistoryItem(
    val sessionId: String,
    val date: String,
    val packageCount: Int,
)

data class CustomerDetailUiState(
    val customer: CustomerEntity,
    val clusters: List<ClusterEntity>,
    val photos: List<String>,
    val totalPackages: Int = 0,
    val deliveredPackages: Int = 0,
    val returnedPackages: Int = 0,
    val rescheduledPackages: Int = 0,
    val pendingPackages: Int = 0,
    val deliveredPercent: Int = 0,
    val sessionHistory: List<SessionHistoryItem> = emptyList(),
    val visits: List<CustomerVisitEntity> = emptyList(),
    val activeVisit: CustomerVisitEntity? = null,
)

private data class DetailBase(
    val customer: CustomerEntity?,
    val links: List<com.anfaro.courier.core.database.entity.CustomerClusterEntity>,
    val clustersWithCount: List<com.anfaro.courier.core.database.dao.ClusterWithCount>,
    val visits: List<CustomerVisitEntity>,
)

data class CustomerEditorState(
    val customerId: String,
    val name: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val landmark: String = "",
    val accessInfo: String = "",
    val notes: String = "",
    val selectedClusterIds: Set<String> = emptySet(),
    val draftPhotos: List<String> = emptyList(),
    val isUploadingPhoto: Boolean = false,
    val latitude: String = "",
    val longitude: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isExisting: Boolean = false,
    val error: String? = null,
    val existing: CustomerEntity? = null,
)

enum class DeliveryHistoryPreset { ALL, THIS_MONTH, LAST_30_DAYS, CUSTOM }

data class DeliveryHistoryEntry(
    val deliveryId: String,
    val sessionId: String,
    val date: String,
    val status: String,
    val packages: Int,
    val incomingTimeMillis: Long?,
)

data class CustomerDeliveryHistoryUiState(
    val customer: CustomerEntity? = null,
    val preset: DeliveryHistoryPreset = DeliveryHistoryPreset.ALL,
    val customStart: java.time.LocalDate? = null,
    val customEnd: java.time.LocalDate? = null,
    val entries: List<DeliveryHistoryEntry> = emptyList(),
    val delivered: Int = 0,
    val returned: Int = 0,
    val rescheduled: Int = 0,
    val pending: Int = 0,
) {
    val total: Int get() = delivered + returned + rescheduled + pending
    val sessionCount: Int get() = entries.map { it.sessionId }.distinct().size
    fun fraction(count: Int): Float = if (total > 0) count.toFloat() / total.toFloat() else 0f
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CustomersViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    clusterRepository: ClusterRepository,
    private val visitRepository: VisitRepository,
    private val housePhotoRepository: HousePhotoRepository,
    private val sessionRepository: SessionRepository,
    private val syncRepository: SyncRepository,
    private val syncApi: SyncApi,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedClusterId = MutableStateFlow<String?>(null)
    private val quickFilter = MutableStateFlow(CustomerQuickFilter.ALL)
    private val sort = MutableStateFlow(CustomerSort.NEWEST)

    private val visitStats: StateFlow<Map<String, VisitStats>> = visitRepository.observeAllVisits()
        .map { visits ->
            visits.groupBy { it.customerId }.mapValues { (_, customerVisits) ->
                VisitStats(
                    count = customerVisits.size,
                    latestVisitedAt = customerVisits.maxOfOrNull { it.visitedAt },
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    private val allCustomersForStats = customerRepository.observeCustomers("", null)
        .map { list -> list.filterNot { SystemCustomers.isSystemCustomer(it) } }

    private val _editorState = MutableStateFlow<CustomerEditorState?>(null)
    val editorState: StateFlow<CustomerEditorState?> = _editorState.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val selectedEditorCustomerId: Flow<String?> = _editorState
        .map { it?.customerId }
        .distinctUntilChanged()

    val visits: StateFlow<List<CustomerVisitEntity>> = selectedEditorCustomerId
        .flatMapLatest { customerId ->
            if (customerId == null) flowOf(emptyList()) else visitRepository.observeVisits(customerId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val activeVisit: StateFlow<CustomerVisitEntity?> = selectedEditorCustomerId
        .flatMapLatest { customerId ->
            if (customerId == null) flowOf(null) else visitRepository.observeActiveVisit(customerId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val viewingCustomerId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val detailState: StateFlow<CustomerDetailUiState?> = viewingCustomerId
        .flatMapLatest { customerId ->
            if (customerId == null) {
                flowOf(null)
            } else {
                combine(
                    combine(
                        customerRepository.observeCustomer(customerId),
                        customerRepository.observeAllLinks(),
                        clusterRepository.observeClusters(),
                        visitRepository.observeVisits(customerId),
                    ) { customer, links, clustersWithCount, visits ->
                        DetailBase(customer, links, clustersWithCount, visits)
                    },
                    sessionRepository.observeDeliveriesForCustomer(customerId),
                    sessionRepository.observeSessions(),
                ) { base, deliveries, sessions ->
                    val customer = base.customer
                    val links = base.links
                    val clustersWithCount = base.clustersWithCount
                    val visits = base.visits
                    if (customer == null) {
                        null
                    } else if (SystemCustomers.isSystemCustomer(customer)) {
                        CustomerDetailUiState(
                            customer = customer,
                            clusters = emptyList(),
                            photos = emptyList(),
                            totalPackages = 0,
                            deliveredPackages = 0,
                            returnedPackages = 0,
                            rescheduledPackages = 0,
                            pendingPackages = 0,
                            deliveredPercent = 0,
                            sessionHistory = emptyList(),
                            visits = emptyList(),
                            activeVisit = null,
                        )
                    } else {
                        val clustersById = clustersWithCount.associate { it.cluster.id to it.cluster }
                        val customerClusters = links
                            .filter { it.customerId == customerId }
                            .mapNotNull { clustersById[it.clusterId] }
                        val totalPackages = deliveries.sumOf { it.packages.toIntOrNull() ?: 0 }
                        val deliveredPackages = deliveries
                            .filter { it.status == SessionRepository.STATUS_DELIVERED }
                            .sumOf { it.packages.toIntOrNull() ?: 0 }
                        val returnedPackages = deliveries
                            .filter { it.status == SessionRepository.STATUS_RETURNED }
                            .sumOf { it.packages.toIntOrNull() ?: 0 }
                        val rescheduledPackages = deliveries
                            .filter { it.status == SessionRepository.STATUS_RESCHEDULED }
                            .sumOf { it.packages.toIntOrNull() ?: 0 }
                        val pendingPackages = (totalPackages - deliveredPackages - returnedPackages - rescheduledPackages).coerceAtLeast(0)
                        val percent = if (totalPackages > 0) {
                            (deliveredPackages * 100f / totalPackages).toInt()
                        } else {
                            0
                        }
                        val dateBySessionId = sessions.associate { it.id to it.date }
                        val history = deliveries
                            .groupBy { it.sessionId }
                            .map { (sessionId, sessionDeliveries) ->
                                SessionHistoryItem(
                                    sessionId = sessionId,
                                    date = dateBySessionId[sessionId].orEmpty(),
                                    packageCount = sessionDeliveries.sumOf {
                                        it.packages.toIntOrNull() ?: 0
                                    },
                                )
                            }
                            .sortedByDescending { it.date }
                        CustomerDetailUiState(
                            customer = customer,
                            clusters = customerClusters,
                            photos = housePhotoUrls(customer),
                            totalPackages = totalPackages,
                            deliveredPackages = deliveredPackages,
                            returnedPackages = returnedPackages,
                            rescheduledPackages = rescheduledPackages,
                            pendingPackages = pendingPackages,
                            deliveredPercent = percent,
                            sessionHistory = history,
                            visits = visits,
                            activeVisit = visits.firstOrNull { it.checkedOutAt == null },
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun openCustomerDetails(id: String) {
        viewingCustomerId.value = id
    }

    fun closeCustomerDetails() {
        viewingCustomerId.value = null
    }

    fun shareCustomerLink(customerId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val session = sessionStore.session.value
            if (session == null) {
                onResult(null)
                return@launch
            }
            runCatching {
                syncApi.createShareToken(session.token, customerId, session.baseUrl)
            }.onSuccess { token ->
                onResult("${session.baseUrl}share/$token")
            }.onFailure { error ->
                _message.value = error.message ?: "Failed to create share link"
                onResult(null)
            }
        }
    }

    private val filteredCustomers = combine(searchQuery, selectedClusterId) { query, clusterId ->
        query to clusterId
    }.flatMapLatest { (query, clusterId) ->
        customerRepository.observeCustomers(query, clusterId)
            .map { list -> list.filterNot { SystemCustomers.isSystemCustomer(it) } }
    }

    val uiState: StateFlow<CustomersUiState> = combine(
        combine(
            searchQuery,
            selectedClusterId,
            clusterRepository.observeClusters(),
            filteredCustomers,
            customerRepository.observeAllLinks(),
        ) { query, clusterId, clusters, customers, links ->
            val clusterNames = clusters.associate { it.cluster.id to it.cluster.name }
            val linksByCustomer = links.groupBy({ it.customerId }, { it.clusterId })
            CustomersUiState(
                query = query,
                selectedClusterId = clusterId,
                clusters = clusters.map { it.cluster },
                clusterCounts = clusters.associate { it.cluster.id to it.customerCount },
                customers = customers.map { customer ->
                    CustomerListItem(
                        customer = customer,
                        clusterNames = linksByCustomer[customer.id]
                            .orEmpty()
                            .mapNotNull { clusterNames[it] },
                    )
                },
            )
        },
        combine(quickFilter, sort, visitStats, allCustomersForStats) { filter, sortOrder, stats, all ->
            Triple(filter, sortOrder, stats) to all
        },
    ) { base, (options, all) ->
        val (filter, sortOrder, stats) = options
        val allIds = all.map { it.id }.toSet()
        base.copy(
            customers = applyCustomerListOptions(base.customers, filter, sortOrder, stats).map { item ->
                item.copy(
                    visited = (stats[item.customer.id]?.count ?: 0) > 0,
                    visitCount = stats[item.customer.id]?.count ?: 0,
                )
            },
            totalCount = all.size,
            pinnedCount = all.count { hasPin(it) },
            visitedCount = stats.keys.count { it in allIds },
            quickFilter = filter,
            sort = sortOrder,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomersUiState(),
    )

    fun onQuickFilterChange(filter: CustomerQuickFilter) {
        quickFilter.value = filter
    }

    fun onSortChange(value: CustomerSort) {
        sort.value = value
    }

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

    fun onQueryChange(value: String) {
        searchQuery.value = value
    }

    fun onClusterFilterToggle(clusterId: String?) {
        selectedClusterId.value = when {
            clusterId == null -> null
            selectedClusterId.value == clusterId -> null
            else -> clusterId
        }
    }

    private val historyPreset = MutableStateFlow(DeliveryHistoryPreset.ALL)
    private val historyCustomRange = MutableStateFlow<Pair<java.time.LocalDate, java.time.LocalDate>?>(null)

    fun setHistoryPreset(preset: DeliveryHistoryPreset) {
        historyPreset.value = preset
        if (preset != DeliveryHistoryPreset.CUSTOM) {
            historyCustomRange.value = null
        }
    }

    fun setHistoryCustomRange(start: java.time.LocalDate, end: java.time.LocalDate) {
        val ordered = if (start.isAfter(end)) end to start else start to end
        historyCustomRange.value = ordered
        historyPreset.value = DeliveryHistoryPreset.CUSTOM
    }

    fun clearHistoryFilter() {
        historyPreset.value = DeliveryHistoryPreset.ALL
        historyCustomRange.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val historyDeliveries = viewingCustomerId
        .flatMapLatest { customerId ->
            if (customerId == null) {
                flowOf(emptyList())
            } else {
                sessionRepository.observeDeliveriesForCustomer(customerId)
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val deliveryHistoryState: StateFlow<CustomerDeliveryHistoryUiState> = combine(
        detailState,
        historyDeliveries,
        sessionRepository.observeSessions(),
        sessionRepository.observeAllIncomings(),
        combine(historyPreset, historyCustomRange) { preset, range -> preset to range },
    ) { detail, deliveries, sessions, incomings, filter ->
        val (preset, customRange) = filter
        val customer = detail?.customer
        if (customer == null) {
            CustomerDeliveryHistoryUiState(preset = preset)
        } else {
            val today = java.time.LocalDate.now()
            val bounds: Pair<java.time.LocalDate, java.time.LocalDate>? = when (preset) {
                DeliveryHistoryPreset.ALL -> null
                DeliveryHistoryPreset.THIS_MONTH -> today.withDayOfMonth(1) to today
                DeliveryHistoryPreset.LAST_30_DAYS -> today.minusDays(29) to today
                DeliveryHistoryPreset.CUSTOM -> customRange
            }
            val dateBySession = sessions.associate { it.id to it.date }
            val timeByIncoming = incomings.associate { it.id to it.time }
            val visibleDeliveries = if (SystemCustomers.isSystemCustomer(customer)) {
                emptyList<com.anfaro.courier.core.database.entity.SessionDeliveryEntity>()
            } else {
                deliveries
            }
            val entries = visibleDeliveries
                .mapNotNull { delivery ->
                    val date = dateBySession[delivery.sessionId] ?: return@mapNotNull null
                    val parsed = runCatching { java.time.LocalDate.parse(date) }.getOrNull()
                        ?: return@mapNotNull null
                    if (bounds != null && (parsed.isBefore(bounds.first) || parsed.isAfter(bounds.second))) {
                        return@mapNotNull null
                    }
                    DeliveryHistoryEntry(
                        deliveryId = delivery.id,
                        sessionId = delivery.sessionId,
                        date = date,
                        status = delivery.status,
                        packages = delivery.packages.toIntOrNull() ?: 0,
                        incomingTimeMillis = timeByIncoming[delivery.incomingId],
                    )
                }
                .sortedWith(
                    compareByDescending<DeliveryHistoryEntry> { it.date }
                        .thenByDescending { it.incomingTimeMillis ?: 0L },
                )
            fun sumStatus(status: String) = entries
                .filter { it.status == status }
                .sumOf { it.packages }
            CustomerDeliveryHistoryUiState(
                customer = customer,
                preset = preset,
                customStart = customRange?.first,
                customEnd = customRange?.second,
                entries = entries,
                delivered = sumStatus(SessionRepository.STATUS_DELIVERED),
                returned = sumStatus(SessionRepository.STATUS_RETURNED),
                rescheduled = sumStatus(SessionRepository.STATUS_RESCHEDULED),
                pending = entries
                    .filter { it.status == SessionRepository.STATUS_PENDING }
                    .sumOf { it.packages },
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomerDeliveryHistoryUiState(),
    )

    init {
        viewModelScope.launch {
            LocationPickStore.result.collect { result ->
                if (result != null) {
                    updateEditor { current ->
                        if (current.customerId == result.customerId) {
                            current.copy(
                                latitude = String.format(java.util.Locale.US, "%.6f", result.latitude),
                                longitude = String.format(java.util.Locale.US, "%.6f", result.longitude),
                                error = null,
                            )
                        } else {
                            current
                        }
                    }
                }
            }
        }
    }

    fun openNewCustomer() {
        _editorState.value = CustomerEditorState(
            customerId = IdGenerator.newId(),
            isExisting = false,
        )
    }

    fun openCustomer(id: String) {
        _editorState.value = CustomerEditorState(
            customerId = id,
            isLoading = true,
            isExisting = true,
        )
        viewModelScope.launch {
            val customer = customerRepository.getCustomer(id)
            val clusterIds = customerRepository.getClusterIdsForCustomer(id)
            if (customer == null) {
                _editorState.value = null
                _message.value = "Customer not found"
            } else {
                val remotePhotos = housePhotoUrls(customer).filter {
                    it.startsWith("http://", ignoreCase = true) ||
                        it.startsWith("https://", ignoreCase = true)
                }
                _editorState.value = CustomerEditorState(
                    customerId = customer.id,
                    name = customer.name,
                    phoneNumber = customer.phoneNumber.orEmpty(),
                    address = customer.address,
                    landmark = customer.landmark.orEmpty(),
                    accessInfo = customer.accessInfo.orEmpty(),
                    notes = customer.notes.orEmpty(),
                    latitude = customer.latitude.orEmpty(),
                    longitude = customer.longitude.orEmpty(),
                    draftPhotos = remotePhotos,
                    selectedClusterIds = clusterIds.toSet(),
                    isExisting = true,
                    existing = customer,
                )
                val pending = housePhotoRepository.pendingStagedPhotos(customer.id)
                val merged = remotePhotos + pending.filter { it !in remotePhotos }
                housePhotoRepository.cleanupOrphanedStaged(merged)
                _editorState.update { current ->
                    if (current?.customerId == customer.id) {
                        current.copy(draftPhotos = merged)
                    } else {
                        current
                    }
                }
            }
        }
    }

    private fun updateEditor(transform: (CustomerEditorState) -> CustomerEditorState) {
        _editorState.update { current -> current?.let(transform) }
    }

    fun onNameChange(value: String) = updateEditor { it.copy(name = value, error = null) }
    fun onPhoneChange(value: String) = updateEditor { it.copy(phoneNumber = value, error = null) }
    fun onAddressChange(value: String) = updateEditor { it.copy(address = value, error = null) }
    fun onLandmarkChange(value: String) = updateEditor { it.copy(landmark = value, error = null) }
    fun onAccessInfoChange(value: String) = updateEditor { it.copy(accessInfo = value, error = null) }
    fun onNotesChange(value: String) = updateEditor { it.copy(notes = value, error = null) }
    fun onLatitudeChange(value: String) = updateEditor { it.copy(latitude = value, error = null) }
    fun onLongitudeChange(value: String) = updateEditor { it.copy(longitude = value, error = null) }

    fun onLocationCaptured(latitude: Double, longitude: Double) {
        updateEditor { current ->
            current.copy(
                latitude = String.format(java.util.Locale.US, "%.6f", latitude),
                longitude = String.format(java.util.Locale.US, "%.6f", longitude),
                error = null,
            )
        }
    }

    fun onClearLocation() {
        updateEditor { it.copy(latitude = "", longitude = "", error = null) }
    }

    fun addEditorPhoto(
        bytes: ByteArray,
        filename: String,
        contentType: String,
        onResult: (Result<String>) -> Unit = {},
    ) {
        val current = _editorState.value ?: return
        if (current.isUploadingPhoto) {
            onResult(Result.failure(IllegalStateException("Upload already in progress")))
            return
        }
        updateEditor { it.copy(isUploadingPhoto = true) }
        viewModelScope.launch {
            val result = housePhotoRepository.stagePhoto(bytes)
            result.onSuccess { entry ->
                updateEditor { state ->
                    state.copy(
                        isUploadingPhoto = false,
                        draftPhotos = if (entry in state.draftPhotos) state.draftPhotos else state.draftPhotos + entry,
                    )
                }
            }.onFailure {
                updateEditor { state -> state.copy(isUploadingPhoto = false) }
            }
            onResult(result)
        }
    }

    fun removeEditorPhoto(entry: String) {
        if (StagedPhotos.isStaged(entry)) {
            viewModelScope.launch { housePhotoRepository.discardStaged(entry) }
        }
        updateEditor { state ->
            state.copy(draftPhotos = state.draftPhotos.filter { it != entry })
        }
    }

    fun toggleClusterSelection(clusterId: String) {
        updateEditor { state ->
            val next = if (clusterId in state.selectedClusterIds) {
                state.selectedClusterIds - clusterId
            } else {
                state.selectedClusterIds + clusterId
            }
            state.copy(selectedClusterIds = next, error = null)
        }
    }

    fun dismissEditor() {
        if (_editorState.value?.isSaving == true) return
        _editorState.value = null
    }

    fun dismissMessage() {
        _message.value = null
    }

    fun saveCustomer() {
        val current = _editorState.value ?: return
        if (current.isSaving) return
        if (current.name.isBlank()) {
            _editorState.value = current.copy(error = "Name is required")
            return
        }
        if (current.address.isBlank()) {
            _editorState.value = current.copy(error = "Address is required")
            return
        }
        val latRaw = current.latitude.trim()
        val lngRaw = current.longitude.trim()
        val parsedLat = latRaw.toDoubleOrNull()
        val parsedLng = lngRaw.toDoubleOrNull()
        val locationValid = when {
            latRaw.isEmpty() && lngRaw.isEmpty() -> true
            parsedLat == null || parsedLng == null -> false
            parsedLat.isNaN() || parsedLng.isNaN() -> false
            parsedLat !in -90.0..90.0 || parsedLng !in -180.0..180.0 -> false
            else -> true
        }
        if (!locationValid) {
            _editorState.value = current.copy(error = "Invalid coordinates")
            return
        }
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true, error = null) }
            val base = current.existing
                ?: CustomerEntity(id = current.customerId, name = "", address = "")
            val remoteDraft = current.draftPhotos.filterNot { StagedPhotos.isStaged(it) }
            val stagedDraft = current.draftPhotos.filter { StagedPhotos.isStaged(it) }
            val coordsChanged = latRaw != (base.latitude ?: "") || lngRaw != (base.longitude ?: "")
            val entity = base.copy(
                name = current.name,
                phoneNumber = current.phoneNumber,
                address = current.address,
                landmark = current.landmark,
                accessInfo = current.accessInfo,
                notes = current.notes,
                latitude = latRaw.ifBlank { null },
                longitude = lngRaw.ifBlank { null },
                // Manual edits (typed, my-location, pick-on-map) are never
                // auto-overwritten; unchanged coords keep prior metadata.
                geocodeSource = if (coordsChanged) "manual" else base.geocodeSource,
                locationAccuracy = if (coordsChanged) null else base.locationAccuracy,
                housePictureUrl = remoteDraft.firstOrNull(),
                housePicturesJson = housePhotoUrlsJson(remoteDraft),
            )
            val saveResult = customerRepository.save(entity, current.selectedClusterIds.toList())
            var enqueueFailure: Throwable? = null
            if (saveResult.isSuccess) {
                for (entry in stagedDraft) {
                    val enqueueResult = housePhotoRepository.enqueuePhotoUpload(entity.id, entry)
                    if (enqueueResult.isFailure) {
                        enqueueFailure = enqueueResult.exceptionOrNull()
                        break
                    }
                }
            }
            if (saveResult.isSuccess && enqueueFailure == null) {
                _editorState.value = null
            } else {
                val error = saveResult.exceptionOrNull() ?: enqueueFailure
                _editorState.update {
                    it?.copy(
                        isSaving = false,
                        error = error?.message ?: "Unable to save customer",
                    )
                }
            }
        }
    }

    fun deleteCustomer(id: String) {
        if (_editorState.value?.isSaving == true) return
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true, error = null) }
            val result = customerRepository.delete(id)
            result.onSuccess {
                if (_editorState.value?.customerId == id) {
                    _editorState.value = null
                }
            }
            result.onFailure { error ->
                _editorState.update {
                    it?.copy(
                        isSaving = false,
                        error = error.message ?: "Unable to delete customer",
                    )
                }
            }
        }
    }

    fun checkIn(notes: String, onResult: (Result<String>) -> Unit) {
        val customerId = _editorState.value?.customerId ?: return
        viewModelScope.launch {
            onResult(visitRepository.checkIn(customerId, notes))
        }
    }

    fun checkOut(visitId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(visitRepository.checkOut(visitId))
        }
    }
}
