package com.anfaro.courier.feature.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.repository.ClusterRepository
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.model.TimelineMapData
import com.anfaro.courier.core.data.repository.SavedRouteRepository
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.network.ApiException
import com.anfaro.courier.core.network.RouteCoordinate
import com.anfaro.courier.core.network.RoutingApi
import com.anfaro.courier.core.network.SyncApi
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.pow
import kotlin.math.sqrt

data class MapCustomer(
    val customer: CustomerEntity,
    val coordinate: RouteCoordinate,
    val clusterIds: Set<String>,
    val clusterNames: List<String>,
)

data class RouteStats(
    val distanceMeters: Double,
    val durationSeconds: Double,
    val stopCount: Int,
    val completionTimeLabel: String,
)

sealed interface MapCameraRequest {
    val nonce: Long

    data class Center(
        val point: RouteCoordinate,
        override val nonce: Long,
    ) : MapCameraRequest

    data class Fit(
        val points: List<RouteCoordinate>,
        override val nonce: Long,
    ) : MapCameraRequest
}

data class MapUiState(
    val customers: List<MapCustomer> = emptyList(),
    val filteredCustomers: List<MapCustomer> = emptyList(),
    val clusters: List<ClusterEntity> = emptyList(),
    val clusterFilterId: String? = null,
    val selectedIds: Set<String> = emptySet(),
    val selectedFiltered: List<MapCustomer> = emptyList(),
    val startCoordinate: RouteCoordinate? = null,
    val pickedCoordinate: RouteCoordinate? = null,
    val infoCustomer: MapCustomer? = null,
    val startLink: String = "",
    val isResolvingStart: Boolean = false,
    val isLocating: Boolean = false,
    val isCalculating: Boolean = false,
    val routeCoordinates: List<RouteCoordinate> = emptyList(),
    val routeOrderIds: List<String> = emptyList(),
    val routeStats: RouteStats? = null,
    val savedRoutes: List<SavedRouteEntity> = emptyList(),
    val cameraRequest: MapCameraRequest? = null,
    val showCustomerList: Boolean = false,
    val showSavedRoutes: Boolean = false,
    val showSaveDialog: Boolean = false,
    val saveName: String = "",
    val isSavingRoute: Boolean = false,
    val message: String? = null,
)

private data class MapLocalState(
    val clusterFilterId: String? = null,
    val selectedIds: Set<String> = emptySet(),
    val startCoordinate: RouteCoordinate? = null,
    val pickedCoordinate: RouteCoordinate? = null,
    val infoCustomerId: String? = null,
    val startLink: String = "",
    val isResolvingStart: Boolean = false,
    val isLocating: Boolean = false,
    val isCalculating: Boolean = false,
    val routeCoordinates: List<RouteCoordinate> = emptyList(),
    val routeOrderIds: List<String> = emptyList(),
    val routeStats: RouteStats? = null,
    val cameraRequest: MapCameraRequest? = null,
    val showCustomerList: Boolean = false,
    val showSavedRoutes: Boolean = false,
    val showSaveDialog: Boolean = false,
    val saveName: String = "",
    val isSavingRoute: Boolean = false,
    val message: String? = null,
)

private data class MapBaseData(
    val customers: List<MapCustomer>,
    val clusters: List<ClusterEntity>,
    val savedRoutes: List<SavedRouteEntity>,
)

internal fun parseCustomerCoordinate(customer: CustomerEntity): RouteCoordinate? =
    parseCoordinate(customer.latitude, customer.longitude)

internal fun parseCoordinate(latitude: String?, longitude: String?): RouteCoordinate? {
    val lat = latitude?.trim()?.toDoubleOrNull() ?: return null
    val lng = longitude?.trim()?.toDoubleOrNull() ?: return null
    if (!lat.isFinite() || !lng.isFinite()) return null
    if (lat == 0.0 || lng == 0.0) return null
    if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
    return RouteCoordinate(latitude = lat, longitude = lng)
}

/**
 * Nearest-neighbor ordering matching the web planner: starts at [start]
 * (or the first stop), repeatedly picks the closest remaining stop, and
 * appends [start] again at the end when a start point was provided.
 */
internal fun planRouteSequence(
    start: RouteCoordinate?,
    stops: List<Pair<String, RouteCoordinate>>,
): Pair<List<String>, List<RouteCoordinate>> {
    if (stops.isEmpty()) return emptyList<String>() to emptyList()
    val origin = start ?: stops.first().second
    val remaining = stops.toMutableList()
    val sequence = mutableListOf(origin)
    val orderedIds = mutableListOf<String>()
    var current = origin
    while (remaining.isNotEmpty()) {
        var nearestIdx = 0
        var minDistance = Double.POSITIVE_INFINITY
        remaining.forEachIndexed { index, stop ->
            val dx = current.latitude - stop.second.latitude
            val dy = current.longitude - stop.second.longitude
            val dist = sqrt(dx.pow(2) + dy.pow(2))
            if (dist < minDistance) {
                minDistance = dist
                nearestIdx = index
            }
        }
        val next = remaining.removeAt(nearestIdx)
        current = next.second
        sequence.add(current)
        orderedIds.add(next.first)
    }
    if (start != null) sequence.add(start)
    return orderedIds to sequence
}


// ---------------------------------------------------------------------------
// Map History (session timeline day map)
// ---------------------------------------------------------------------------

enum class TimelineMapPhase { Loading, Ready, Offline }

data class TimelineMapUiState(
    val phase: TimelineMapPhase = TimelineMapPhase.Loading,
    /** Successful per-leg road geometries, in leg order. Legs without a
     *  road are simply absent — the line is cut between those pins. */
    val segments: List<List<RouteCoordinate>> = emptyList(),
    val completedLegs: Int = 0,
    val totalLegs: Int = 0,
)

/**
 * Orders per-leg results into drawable segments. Legs are keyed by
 * their index in the eligible-leg list; missing entries (no road) are
 * skipped, which is what cuts the line. Pure and unit-tested.
 */
internal fun buildRoadSegments(
    legResults: Map<Int, List<RouteCoordinate>>,
): List<List<RouteCoordinate>> =
    legResults.entries
        .sortedBy { it.key }
        .map { it.value }
        .filter { it.size >= 2 }

/** Legs eligible for a road line: consecutive located stops where the
 *  later stop is not separated by a pin-less recorded stop. */
internal fun timelineMapLegs(
    data: TimelineMapData,
): List<Pair<RouteCoordinate, RouteCoordinate>> =
    data.stops.zipWithNext()
        .filter { (_, next) -> !next.breakBefore }
        .map { (from, to) ->
            RouteCoordinate(from.latitude, from.longitude) to
                RouteCoordinate(to.latitude, to.longitude)
        }

internal fun isInternetAvailable(context: Context): Boolean {
    val manager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
        return false
    }
    return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
}

@HiltViewModel
class TimelineMapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val routingApi: RoutingApi,
) : ViewModel() {

    private val _state = MutableStateFlow(TimelineMapUiState())
    val state: StateFlow<TimelineMapUiState> = _state.asStateFlow()

    // Identity of the payload the current state belongs to, so
    // recompositions/rotations do not refetch legs already loaded.
    private var loadedKey: String? = null
    private var loadJob: Job? = null

    private fun keyOf(data: TimelineMapData): String =
        (data.sessionId ?: "") + "|" + data.stops.joinToString(",") { it.stopIndex.toString() }

    fun load(data: TimelineMapData) {
        val key = keyOf(data)
        if (loadedKey == key && loadJob?.isActive != true &&
            _state.value.phase != TimelineMapPhase.Offline
        ) {
            return
        }
        loadedKey = key
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (!isInternetAvailable(context)) {
                _state.value = TimelineMapUiState(phase = TimelineMapPhase.Offline)
                return@launch
            }
            val legs = timelineMapLegs(data)
            _state.value = TimelineMapUiState(
                phase = TimelineMapPhase.Loading,
                totalLegs = legs.size,
            )
            if (legs.isEmpty()) {
                _state.value = TimelineMapUiState(
                    phase = TimelineMapPhase.Ready,
                    totalLegs = 0,
                )
                return@launch
            }
            val results = mutableMapOf<Int, List<RouteCoordinate>>()
            val gate = Semaphore(6)
            // Started up front (bounded by the semaphore) so legs fetch
            // in parallel; awaited in order below for progress updates.
            val deferred = legs.mapIndexed { index, (from, to) ->
                async {
                    gate.withPermit {
                        routingApi.route(listOf(from, to)).getOrNull()?.coordinates
                    }?.takeIf { it.size >= 2 }?.let { index to it }
                }
            }
            var completed = 0
            deferred.forEach { pending ->
                pending.await()?.let { (index, geometry) -> results[index] = geometry }
                completed++
                _state.value = TimelineMapUiState(
                    phase = TimelineMapPhase.Loading,
                    segments = buildRoadSegments(results),
                    completedLegs = completed,
                    totalLegs = legs.size,
                )
            }
            // Connectivity lost mid-fetch reads as the offline screen;
            // online with zero road legs is a valid pins-only map.
            _state.value = if (!isInternetAvailable(context)) {
                TimelineMapUiState(phase = TimelineMapPhase.Offline)
            } else {
                TimelineMapUiState(
                    phase = TimelineMapPhase.Ready,
                    segments = buildRoadSegments(results),
                    completedLegs = legs.size,
                    totalLegs = legs.size,
                )
            }
        }
    }

    /** Retry button on the offline screen: forget the loaded key so the
     *  connectivity gate and leg fetch run again. */
    fun retry(data: TimelineMapData) {
        loadedKey = null
        load(data)
    }
}

private val ETC_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatCompletion(instant: Instant): String =
    instant.atZone(ZoneId.of("Asia/Jakarta")).format(ETC_FORMATTER)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    clusterRepository: ClusterRepository,
    private val savedRouteRepository: SavedRouteRepository,
    private val routingApi: RoutingApi,
    private val syncApi: SyncApi,
    private val sessionStore: SessionStore,
) : ViewModel() {

    private val localState = MutableStateFlow(MapLocalState())
    private var hasInitializedSelection = false
    private var pendingPreselectedIds: List<String>? = null
    private var resolveJob: Job? = null
    private var cameraNonce = 0L

    private val baseData: StateFlow<MapBaseData> = combine(
        customerRepository.observeCustomers("", null),
        customerRepository.observeAllLinks(),
        clusterRepository.observeClusters(),
        savedRouteRepository.observeRoutes(),
    ) { customers, links, clustersWithCount, savedRoutes ->
        val clusters = clustersWithCount.map { it.cluster }
        val clusterNameById = clusters.associate { it.id to it.name }
        val linksByCustomer = links.groupBy({ it.customerId }, { it.clusterId })
        val mapped = customers.mapNotNull { customer ->
            val coordinate = parseCustomerCoordinate(customer) ?: return@mapNotNull null
            val clusterIds = linksByCustomer[customer.id].orEmpty().toSet()
            MapCustomer(
                customer = customer,
                coordinate = coordinate,
                clusterIds = clusterIds,
                clusterNames = clusterIds.mapNotNull { clusterNameById[it] },
            )
        }
        MapBaseData(customers = mapped, clusters = clusters, savedRoutes = savedRoutes)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapBaseData(emptyList(), emptyList(), emptyList()),
    )

    val uiState: StateFlow<MapUiState> = combine(baseData, localState) { base, local ->
        val filtered = if (local.clusterFilterId == null) {
            base.customers
        } else {
            base.customers.filter { local.clusterFilterId in it.clusterIds }
        }
        MapUiState(
            customers = base.customers,
            filteredCustomers = filtered,
            clusters = base.clusters,
            clusterFilterId = local.clusterFilterId,
            selectedIds = local.selectedIds,
            selectedFiltered = filtered.filter { it.customer.id in local.selectedIds },
            startCoordinate = local.startCoordinate,
            pickedCoordinate = local.pickedCoordinate,
            infoCustomer = filtered.firstOrNull { it.customer.id == local.infoCustomerId },
            startLink = local.startLink,
            isResolvingStart = local.isResolvingStart,
            isLocating = local.isLocating,
            isCalculating = local.isCalculating,
            routeCoordinates = local.routeCoordinates,
            routeOrderIds = local.routeOrderIds,
            routeStats = local.routeStats,
            savedRoutes = base.savedRoutes,
            cameraRequest = local.cameraRequest,
            showCustomerList = local.showCustomerList,
            showSavedRoutes = local.showSavedRoutes,
            showSaveDialog = local.showSaveDialog,
            saveName = local.saveName,
            isSavingRoute = local.isSavingRoute,
            message = local.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState(),
    )

    init {
        viewModelScope.launch {
            baseData.collect { base ->
                if (!hasInitializedSelection && base.customers.isNotEmpty()) {
                    hasInitializedSelection = true
                    val validIds = base.customers.map { it.customer.id }.toSet()
                    val preselected = pendingPreselectedIds
                    val initialSelected = if (preselected != null) {
                        preselected.filter { it in validIds }.toSet()
                    } else {
                        validIds
                    }
                    pendingPreselectedIds = null
                    localState.update { current ->
                        if (current.selectedIds.isEmpty()) {
                            current.copy(
                                selectedIds = initialSelected,
                                cameraRequest = MapCameraRequest.Fit(
                                    points = base.customers.map { it.coordinate },
                                    nonce = nextNonce(),
                                ),
                            )
                        } else {
                            current
                        }
                    }
                }
            }
        }
    }

    private fun nextNonce(): Long = ++cameraNonce

    fun applyPreselectedIds(ids: List<String>?) {
        if (ids == null) return
        if (!hasInitializedSelection) {
            pendingPreselectedIds = ids
            return
        }
        val validIds = baseData.value.customers.map { it.customer.id }.toSet()
        val selected = ids.filter { it in validIds }.distinct().toSet()
        localState.update {
            it.copy(
                selectedIds = selected,
                clusterFilterId = null,
            )
        }
        val points = baseData.value.customers
            .filter { it.customer.id in selected }
            .map { it.coordinate }
        if (points.isNotEmpty()) {
            localState.update {
                it.copy(cameraRequest = MapCameraRequest.Fit(points, nextNonce()))
            }
        }
    }

    fun setClusterFilter(clusterId: String?) {
        localState.update { it.copy(clusterFilterId = clusterId) }
    }

    fun toggleCustomer(id: String) {
        localState.update { current ->
            val next = if (id in current.selectedIds) {
                current.selectedIds - id
            } else {
                current.selectedIds + id
            }
            current.copy(selectedIds = next)
        }
    }

    fun selectAllFiltered() {
        val ids = uiState.value.filteredCustomers.map { it.customer.id }.toSet()
        localState.update { it.copy(selectedIds = it.selectedIds + ids) }
    }

    fun deselectAll() {
        localState.update { it.copy(selectedIds = emptySet()) }
    }

    fun setShowCustomerList(show: Boolean) {
        localState.update { it.copy(showCustomerList = show) }
    }

    fun setShowSavedRoutes(show: Boolean) {
        localState.update { it.copy(showSavedRoutes = show) }
    }

    fun setShowSaveDialog(show: Boolean) {
        localState.update {
            it.copy(
                showSaveDialog = show,
                saveName = if (show) it.saveName else "",
                isSavingRoute = if (show) it.isSavingRoute else false,
            )
        }
    }

    fun onSaveNameChange(value: String) {
        localState.update { it.copy(saveName = value) }
    }

    fun dismissMessage() {
        localState.update { it.copy(message = null) }
    }

    fun showMessage(message: String) {
        localState.update { it.copy(message = message) }
    }

    fun onStartLinkChange(value: String) {
        localState.update { it.copy(startLink = value) }
        val trimmed = value.trim()
        if (isGoogleMapsLink(trimmed)) {
            resolveStartLink(trimmed)
        }
    }

    private fun isGoogleMapsLink(url: String): Boolean =
        url.contains("google.com/maps") ||
            url.contains("goo.gl/maps") ||
            url.contains("maps.app.goo.gl") ||
            url.contains("maps.google.com")

    private fun resolveStartLink(url: String) {
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch {
            val session = sessionStore.session.value
            if (session == null) {
                localState.update {
                    it.copy(isResolvingStart = false, message = "Session expired. Please log in again.")
                }
                return@launch
            }
            localState.update { it.copy(isResolvingStart = true) }
            try {
                val response = syncApi.resolveMapLink(
                    token = session.token,
                    url = url,
                    baseUrl = session.baseUrl,
                )
                val coordinate = parseCoordinate(response.lat, response.lng)
                if (coordinate != null) {
                    localState.update {
                        it.copy(
                            startCoordinate = coordinate,
                            startLink = "",
                            isResolvingStart = false,
                            cameraRequest = MapCameraRequest.Center(coordinate, nextNonce()),
                        )
                    }
                } else {
                    localState.update {
                        it.copy(
                            isResolvingStart = false,
                            message = response.error ?: response.message
                                ?: "Could not extract coordinates from that link",
                        )
                    }
                }
            } catch (e: ApiException) {
                localState.update { it.copy(isResolvingStart = false, message = e.message) }
            } catch (e: Exception) {
                localState.update {
                    it.copy(isResolvingStart = false, message = "Failed to resolve location")
                }
            }
        }
    }

    fun clearStart() {
        resolveJob?.cancel()
        localState.update {
            it.copy(startCoordinate = null, startLink = "", isResolvingStart = false)
        }
    }

    fun setLocating(locating: Boolean) {
        localState.update { it.copy(isLocating = locating) }
    }

    fun showCustomerInfo(customerId: String) {
        localState.update { it.copy(infoCustomerId = customerId) }
    }

    fun clearCustomerInfo() {
        localState.update { it.copy(infoCustomerId = null) }
    }

    fun setPickedCoordinate(coordinate: RouteCoordinate?) {
        localState.update { it.copy(pickedCoordinate = coordinate) }
    }

    fun setMyLocation(coordinate: RouteCoordinate) {
        localState.update {
            it.copy(
                startCoordinate = coordinate,
                isLocating = false,
                cameraRequest = MapCameraRequest.Center(coordinate, nextNonce()),
            )
        }
    }

    fun calculateRoute() {
        if (localState.value.isCalculating) return
        val selected = uiState.value.selectedFiltered
        if (selected.isEmpty()) {
            localState.update { it.copy(message = "Please select at least one customer") }
            return
        }
        val start = localState.value.startCoordinate
        val stops = selected.map { it.customer.id to it.coordinate }
        val (orderedIds, sequence) = planRouteSequence(start, stops)
        localState.update {
            it.copy(
                isCalculating = true,
                routeOrderIds = orderedIds,
                routeStats = null,
            )
        }
        viewModelScope.launch {
            val result = if (sequence.size >= 2) {
                routingApi.route(sequence)
            } else {
                Result.failure(IllegalStateException("Route needs at least two points"))
            }
            result.onSuccess { routing ->
                val totalSeconds = routing.durationSeconds + selected.size * 300.0
                val completion = Instant.now().plusSeconds(totalSeconds.toLong())
                localState.update {
                    it.copy(
                        isCalculating = false,
                        routeCoordinates = routing.coordinates,
                        routeStats = RouteStats(
                            distanceMeters = routing.distanceMeters,
                            durationSeconds = totalSeconds,
                            stopCount = selected.size,
                            completionTimeLabel = formatCompletion(completion),
                        ),
                        cameraRequest = MapCameraRequest.Fit(routing.coordinates, nextNonce()),
                    )
                }
            }.onFailure {
                localState.update { current ->
                    current.copy(
                        isCalculating = false,
                        routeCoordinates = sequence,
                        routeStats = null,
                        cameraRequest = MapCameraRequest.Fit(sequence, nextNonce()),
                        message = "Showing straight-line route",
                    )
                }
            }
        }
    }

    fun clearRoute() {
        localState.update {
            it.copy(routeCoordinates = emptyList(), routeStats = null, routeOrderIds = emptyList())
        }
    }

    fun saveRoute() {
        val current = localState.value
        if (current.isSavingRoute) return
        val name = current.saveName.trim()
        if (name.isEmpty()) {
            localState.update { it.copy(message = "Route name is required") }
            return
        }
        val selected = uiState.value.selectedFiltered
        if (selected.isEmpty()) {
            localState.update { it.copy(message = "Please select at least one customer") }
            return
        }
        val start = current.startCoordinate
        localState.update { it.copy(isSavingRoute = true) }
        viewModelScope.launch {
            val result = savedRouteRepository.saveRoute(
                name = name,
                customerIds = selected.map { it.customer.id },
                startLat = start?.latitude?.toString(),
                startLng = start?.longitude?.toString(),
            )
            result.onSuccess {
                localState.update {
                    it.copy(
                        isSavingRoute = false,
                        showSaveDialog = false,
                        saveName = "",
                        message = "Route saved!",
                    )
                }
            }.onFailure { error ->
                localState.update {
                    it.copy(
                        isSavingRoute = false,
                        message = error.message ?: "Failed to save route",
                    )
                }
            }
        }
    }

    fun loadRoute(route: SavedRouteEntity) {
        val validIds = baseData.value.customers.map { it.customer.id }.toSet()
        val ids = savedRouteRepository.customerIdsFor(route).filter { it in validIds }
        val startCoordinate = if (route.startLat != null && route.startLng != null) {
            parseCoordinate(route.startLat, route.startLng)
        } else {
            null
        }
        localState.update {
            it.copy(
                selectedIds = ids.toSet(),
                startCoordinate = startCoordinate,
                showSavedRoutes = false,
                routeCoordinates = emptyList(),
                routeStats = null,
                routeOrderIds = emptyList(),
                message = "Loaded: ${route.name}",
                cameraRequest = startCoordinate?.let { point ->
                    MapCameraRequest.Center(point, nextNonce())
                } ?: it.cameraRequest,
            )
        }
    }

    fun deleteSavedRoute(id: String) {
        viewModelScope.launch {
            val result = savedRouteRepository.deleteRoute(id)
            result.onSuccess {
                localState.update { it.copy(message = "Route deleted") }
            }.onFailure { error ->
                localState.update {
                    it.copy(message = error.message ?: "Failed to delete route")
                }
            }
        }
    }
}
