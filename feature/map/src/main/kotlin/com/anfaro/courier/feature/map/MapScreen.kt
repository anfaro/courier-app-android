package com.anfaro.courier.feature.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PointF
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.data.util.CurrentLocationFetcher
import kotlinx.coroutines.launch
import com.anfaro.courier.core.designsystem.components.CourierButton
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.data.model.TimelineMapData
import com.anfaro.courier.core.data.model.TimelineMapStop
import com.anfaro.courier.core.network.RouteCoordinate
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.min

private const val CUSTOMERS_SOURCE = "courier-customers"
private const val START_SOURCE = "courier-start"
private const val ROUTE_SOURCE = "courier-route"
private const val ROUTE_LAYER = "courier-route-layer"
private const val ROUTE_CASING_LAYER = "courier-route-casing-layer"
private const val UNSELECTED_LAYER = "courier-unselected-layer"
private const val SELECTED_LAYER = "courier-selected-layer"
private const val START_LAYER = "courier-start-layer"
private const val CLUSTER_LAYER = "courier-cluster-layer"
private const val CLUSTER_COUNT_LAYER = "courier-cluster-count-layer"
private const val SELECTED_SOURCE = "courier-selected-customers"
private const val HISTORY_SOURCE = "courier-history"
private const val HISTORY_LAYER_PREFIX = "courier-history-layer-"
private const val HISTORY_TEXT_LAYER = "courier-history-text-layer"

private val MAP_STYLE_JSON = """
    {
      "version": 8,
      "name": "Courier OSM",
      "glyphs": "https://demotiles.maplibre.org/font/{fontstack}/{range}.pbf",
      "sources": {
        "osm": {
          "type": "raster",
          "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
          "tileSize": 256,
          "attribution": "© OpenStreetMap contributors"
        }
      },
      "layers": [
        {
          "id": "osm",
          "type": "raster",
          "source": "osm"
        }
      ]
    }
""".trimIndent()

@Composable
fun MapRoute(
    preselectedCustomerIds: List<String>? = null,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    locationPickMode: Boolean = false,
    onLocationPicked: (Double, Double) -> Unit = { _, _ -> },
    onLocationPickExit: () -> Unit = {},
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(preselectedCustomerIds) {
        viewModel.applyPreselectedIds(preselectedCustomerIds)
    }

    val permissionDeniedMessage = stringResource(R.string.map_location_permission)
    val locationFailedMessage = stringResource(R.string.map_location_failed)
    var hasLocationPermission by remember {
        mutableStateOf(context.hasLocationPermission())
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            context.hasLocationPermission()
        if (!hasLocationPermission) {
            viewModel.showMessage(permissionDeniedMessage)
        }
    }

    fun locate() {
        if (!context.hasLocationPermission()) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
            return
        }
        viewModel.setLocating(true)
        fetchCurrentLocation(
            context = context,
            onFound = { coordinate -> viewModel.setMyLocation(coordinate) },
            onError = {
                viewModel.setLocating(false)
                viewModel.showMessage(locationFailedMessage)
            },
        )
    }

    MapScreen(
        state = state,
        modifier = modifier,
        bottomInset = bottomInset,
        locationPickMode = locationPickMode,
        onLocationPicked = onLocationPicked,
        onLocationPickExit = onLocationPickExit,
        onPickedCoordinateChange = viewModel::setPickedCoordinate,
        onPinTap = { id ->
            viewModel.toggleCustomer(id)
            viewModel.showCustomerInfo(id)
        },
        onClearCustomerInfo = viewModel::clearCustomerInfo,
        onToggleCustomer = viewModel::toggleCustomer,
        onSelectAllFiltered = viewModel::selectAllFiltered,
        onDeselectAll = viewModel::deselectAll,
        onClusterFilterChange = viewModel::setClusterFilter,
        onShowCustomerList = { viewModel.setShowCustomerList(it) },
        onShowSavedRoutes = { viewModel.setShowSavedRoutes(it) },
        onMyLocation = { locate() },
        onStartLinkChange = viewModel::onStartLinkChange,
        onClearStart = viewModel::clearStart,
        onCalculate = viewModel::calculateRoute,
        onClearRoute = viewModel::clearRoute,
        onOpenSaveDialog = { viewModel.setShowSaveDialog(true) },
        onDismissSaveDialog = { viewModel.setShowSaveDialog(false) },
        onSaveNameChange = viewModel::onSaveNameChange,
        onSaveRoute = viewModel::saveRoute,
        onLoadRoute = viewModel::loadRoute,
        onDeleteSavedRoute = viewModel::deleteSavedRoute,
        onDismissMessage = viewModel::dismissMessage,
    )
}


/** One numbered Map History pin: all stops at one coordinate share a
 *  pin labeled with the first stop there; the sheet lists them all. */
internal data class TimelineHistoryPin(
    val key: String,
    val coordinate: RouteCoordinate,
    val label: String,
    val status: String,
    val stops: List<TimelineMapStop>,
)

/** Stops this close to a pin group's centroid share one numbered pin
 *  (the sheet lists them all) instead of stacking illegible circles. */
internal const val HISTORY_PIN_GROUP_RADIUS_METERS = 80.0

internal fun historyDistanceMeters(
    lat1: Double, lng1: Double, lat2: Double, lng2: Double,
): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2)
    return 6_371_000.0 * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
}

internal fun timelineHistoryPins(data: TimelineMapData): List<TimelineHistoryPin> {
    val groups = mutableListOf<MutableList<TimelineMapStop>>()
    data.stops.sortedBy { it.stopIndex }.forEach { stop ->
        val group = groups.firstOrNull { members ->
            val centroidLat = members.map { it.latitude }.average()
            val centroidLng = members.map { it.longitude }.average()
            historyDistanceMeters(
                centroidLat, centroidLng, stop.latitude, stop.longitude,
            ) <= HISTORY_PIN_GROUP_RADIUS_METERS
        }
        if (group != null) group.add(stop) else groups.add(mutableListOf(stop))
    }
    return groups.map { members ->
        val first = members.first()
        TimelineHistoryPin(
            key = "${first.latitude},${first.longitude}",
            coordinate = RouteCoordinate(
                members.map { it.latitude }.average(),
                members.map { it.longitude }.average(),
            ),
            label = first.stopIndex.toString(),
            status = first.status,
            stops = members.toList(),
        )
    }
}

private val TIMELINE_MAP_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineMapRoute(
    data: TimelineMapData?,
    onBack: () -> Unit,
    onOpenCustomer: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TimelineMapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    var selectedPinKey by remember(data) { mutableStateOf<String?>(null) }
    var shownPinKey by remember(data) { mutableStateOf<String?>(null) }
    SideEffect {
        if (selectedPinKey != null) shownPinKey = selectedPinKey
    }

    LaunchedEffect(data) {
        if (data != null) viewModel.load(data)
    }

    Column(modifier = modifier.fillMaxSize()) {
        val subtitle = listOfNotNull(
            data?.sessionDateLabel?.takeIf { it.isNotBlank() },
            data?.totalDistanceLabel?.takeIf { it.isNotBlank() },
            if (data != null && data.locatedStops < data.recordedStops) {
                stringResource(
                    R.string.timeline_map_located_count,
                    data.locatedStops,
                    data.recordedStops,
                )
            } else {
                null
            },
        ).joinToString(" \u00b7 ").takeIf { it.isNotBlank() }
        CourierDetailAppBar(
            title = stringResource(R.string.timeline_map_title),
            subtitle = subtitle,
            onBack = onBack,
            backContentDescription = stringResource(R.string.timeline_map_back),
        )
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.timeline_map_offline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        val pins = remember(data) { timelineHistoryPins(data) }
        val cameraRequest = remember(data) {
            MapCameraRequest.Fit(pins.map { it.coordinate }, 1L)
        }

        if (state.phase == TimelineMapPhase.Offline) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.timeline_map_offline),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    CourierButton(
                        text = stringResource(R.string.timeline_map_retry),
                        onClick = { viewModel.retry(data) },
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                CourierMapView(
                    customers = emptyList(),
                    selectedIds = emptySet(),
                    start = null,
                    route = emptyList(),
                    routeColor = MaterialTheme.colorScheme.primary,
                    routeSegments = state.segments,
                    historyPins = pins,
                    onHistoryPinTap = { key -> selectedPinKey = key },
                    cameraRequest = cameraRequest,
                    onCustomerTap = {},
                    modifier = Modifier.fillMaxSize(),
                )

                if (state.phase == TimelineMapPhase.Loading) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowElevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = stringResource(
                                    R.string.timeline_map_loading,
                                    state.completedLegs,
                                    state.totalLegs,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }

    // Pin detail sheet: every stop recorded at that coordinate.
    val shownPin = pinsOrNull(data, shownPinKey)
    if (data != null) {
        CourierModalBottomSheet(
            show = selectedPinKey != null,
            onDismissRequest = { selectedPinKey = null },
        ) {
            val pin = shownPin ?: return@CourierModalBottomSheet
            val first = pin.stops.first()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = first.customerName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                R.string.timeline_map_stops_at_pin,
                                pin.stops.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { selectedPinKey = null }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.timeline_map_close),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pin.stops.forEach { stop ->
                        TimelineMapStopRow(
                            stop = stop,
                            locale = locale,
                            onClick = { onOpenCustomer(stop.customerId) },
                        )
                    }
                }
            }
        }
    }
}

private fun pinsOrNull(data: TimelineMapData?, key: String?): TimelineHistoryPin? {
    if (data == null || key == null) return null
    return timelineHistoryPins(data).firstOrNull { it.key == key }
}

@Composable
private fun TimelineMapStopRow(
    stop: TimelineMapStop,
    locale: java.util.Locale,
    onClick: () -> Unit,
) {
    val time = Instant.ofEpochMilli(stop.statusAt)
        .atZone(ZoneId.systemDefault())
        .format(TIMELINE_MAP_TIME_FORMATTER)
    val statusLabel = stringResource(
        when (stop.status) {
            "delivered" -> R.string.timeline_map_status_delivered
            "returned" -> R.string.timeline_map_status_returned
            "rescheduled" -> R.string.timeline_map_status_rescheduled
            else -> R.string.timeline_map_status_pending
        }
    )
    val legText = stop.legMinutes?.let { minutes ->
        val duration = if (minutes < 60) "${minutes}m" else "${minutes / 60}h ${minutes % 60}m"
        val distance = stop.legKm?.let { km ->
            val meters = (km * 1000).roundToInt()
            if (meters < 1000) "\u2248$meters m" else String.format(locale, "\u2248%.1f km", km)
        }
        listOfNotNull(duration, distance).joinToString(" \u00b7 ")
    }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "#${stop.stopIndex}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$time \u00b7 $statusLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        if (stop.packages > 0) stringResource(
                            R.string.timeline_map_packages,
                            stop.packages,
                        ) else null,
                        legText,
                    ).joinToString(" \u00b7 "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
private fun MapScreen(
    state: MapUiState,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    locationPickMode: Boolean = false,
    onLocationPicked: (Double, Double) -> Unit = { _, _ -> },
    onLocationPickExit: () -> Unit = {},
    onPickedCoordinateChange: (RouteCoordinate?) -> Unit = {},
    onPinTap: (String) -> Unit = {},
    onClearCustomerInfo: () -> Unit = {},
    onToggleCustomer: (String) -> Unit,
    onSelectAllFiltered: () -> Unit,
    onDeselectAll: () -> Unit,
    onClusterFilterChange: (String?) -> Unit,
    onShowCustomerList: (Boolean) -> Unit,
    onShowSavedRoutes: (Boolean) -> Unit,
    onMyLocation: () -> Unit,
    onStartLinkChange: (String) -> Unit,
    onClearStart: () -> Unit,
    onCalculate: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onDismissSaveDialog: () -> Unit,
    onSaveNameChange: (String) -> Unit,
    onSaveRoute: () -> Unit,
    onLoadRoute: (SavedRouteEntity) -> Unit,
    onDeleteSavedRoute: (String) -> Unit,
    onDismissMessage: () -> Unit,
) {
    LaunchedEffect(locationPickMode) {
        if (locationPickMode) onPickedCoordinateChange(null)
    }

    var clusterMenuExpanded by remember { mutableStateOf(false) }
    var plannerExpanded by remember { mutableStateOf(false) }
    val plannerChevronRotation by animateFloatAsState(
        targetValue = if (plannerExpanded) 180f else 0f,
        animationSpec = CourierMotion.snappy(),
        label = "plannerChevron",
    )
    val selectedClusterName = state.clusters
        .firstOrNull { it.id == state.clusterFilterId }?.name

    state.message?.let { message ->
        LaunchedEffect(message) {
            kotlinx.coroutines.delay(3_500L)
            onDismissMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val panelMaxHeight = maxHeight * 0.62f
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { clusterMenuExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = selectedClusterName
                                    ?: stringResource(R.string.map_all_customers, state.filteredCustomers.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = clusterMenuExpanded,
                        onDismissRequest = { clusterMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(R.string.map_all_customers, state.customers.size))
                            },
                            onClick = {
                                onClusterFilterChange(null)
                                clusterMenuExpanded = false
                            },
                        )
                        state.clusters.forEach { cluster ->
                            DropdownMenuItem(
                                text = { Text(cluster.name) },
                                onClick = {
                                    onClusterFilterChange(cluster.id)
                                    clusterMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                BadgedBox(
                    badge = {
                        if (state.selectedIds.isNotEmpty()) {
                            Badge { Text(state.selectedIds.size.toString()) }
                        }
                    },
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (state.showCustomerList) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (state.showCustomerList) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    ) {
                        IconButton(onClick = { onShowCustomerList(true) }) {
                            Icon(
                                imageVector = Icons.Outlined.List,
                                contentDescription = stringResource(R.string.cd_map_customer_list),
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            CourierMapView(
                customers = state.filteredCustomers,
                selectedIds = state.selectedIds,
                start = if (locationPickMode) state.pickedCoordinate else state.startCoordinate,
                onMapTapCoordinate = if (locationPickMode) {
                    { coordinate -> onPickedCoordinateChange(coordinate) }
                } else {
                    null
                },
                onCustomerPinTap = if (locationPickMode) null else onPinTap,
                onMapEmptyTap = if (locationPickMode) null else onClearCustomerInfo,
                route = state.routeCoordinates,
                cameraRequest = state.cameraRequest,
                onCustomerTap = onToggleCustomer,
                modifier = Modifier.fillMaxSize(),
            )

            if (state.customers.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = stringResource(R.string.map_no_customers),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = LocalCourierTokens.current.textPrimary,
                border = BorderStroke(1.dp, LocalCourierTokens.current.cardBorder),
                shadowElevation = 4.dp,
            ) {
                IconButton(
                    onClick = onMyLocation,
                    enabled = !state.isLocating,
                ) {
                    if (state.isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = stringResource(R.string.cd_map_my_location),
                        )
                    }
                }
            }

            if (locationPickMode) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = stringResource(R.string.map_pick_location_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            state.message?.let { message ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            if (!locationPickMode) {
                state.infoCustomer?.let { info ->
                    val infoContext = LocalContext.current
                    val customer = info.customer
                    val isSelected = customer.id in state.selectedIds
                    val orderIndex = state.routeOrderIds.indexOf(customer.id)
                    val scheme = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                        shape = MaterialTheme.shapes.large,
                        color = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        shadowElevation = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = CircleShape,
                                    color = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer,
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = customer.name.trim().firstOrNull()?.uppercase() ?: "?",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = (if (orderIndex >= 0) "#${orderIndex + 1} " else "") + customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (customer.address.isNotBlank()) {
                                        Text(
                                            text = customer.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(onClick = onClearCustomerInfo) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.map_cancel),
                                    )
                                }
                            }
                            if (!customer.landmark.isNullOrBlank()) {
                                Text(
                                    text = customer.landmark.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            val clusterNames = info.clusterIds.mapNotNull { clusterId ->
                                state.clusters.firstOrNull { it.id == clusterId }?.name
                            }
                            if (clusterNames.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    clusterNames.forEach { name ->
                                        com.anfaro.courier.core.designsystem.components.StatusPill(text = name)
                                    }
                                }
                            }
                            Text(
                                text = String.format(
                                    java.util.Locale.US,
                                    "%.6f, %.6f",
                                    info.coordinate.latitude,
                                    info.coordinate.longitude,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onToggleCustomer(customer.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) scheme.errorContainer else scheme.primary,
                                        contentColor = if (isSelected) scheme.onErrorContainer else scheme.onPrimary,
                                    ),
                                ) {
                                    Text(
                                        stringResource(
                                            if (isSelected) R.string.map_remove_stop else R.string.map_add_stop,
                                        ),
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            infoContext.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(
                                                        "https://www.google.com/maps/dir/?api=1&destination=${info.coordinate.latitude},${info.coordinate.longitude}",
                                                    ),
                                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Navigation,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.map_navigate))
                                }
                                if (!customer.phoneNumber.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                infoContext.startActivity(
                                                    android.content.Intent(
                                                        android.content.Intent.ACTION_DIAL,
                                                        android.net.Uri.parse("tel:${customer.phoneNumber}"),
                                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        },
                                        shape = CircleShape,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Call,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.map_call))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        if (!locationPickMode) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = bottomInset + 12.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = LocalCourierTokens.current.textPrimary,
            border = BorderStroke(1.dp, LocalCourierTokens.current.cardBorder),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (plannerExpanded) panelMaxHeight else 240.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.map_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onCalculate,
                        enabled = state.selectedFiltered.isNotEmpty() && !state.isCalculating,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        if (state.isCalculating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.map_calculating))
                        } else {
                            Text(stringResource(R.string.map_calculate_count, state.selectedFiltered.size))
                        }
                    }
                    IconButton(onClick = { plannerExpanded = !plannerExpanded }) {
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = stringResource(
                                if (plannerExpanded) R.string.map_planner_collapse else R.string.map_planner_expand,
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(plannerChevronRotation),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = plannerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.map_start_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = state.startLink,
                            onValueChange = onStartLinkChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            placeholder = {
                                val start = state.startCoordinate
                                Text(
                                    text = if (start != null) {
                                        stringResource(
                                            R.string.map_start_coords,
                                            start.latitude,
                                            start.longitude,
                                        )
                                    } else {
                                        stringResource(R.string.map_start_hint)
                                    },
                                )
                            },
                            trailingIcon = {
                                when {
                                    state.isResolvingStart -> CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    state.startCoordinate != null && state.startLink.isEmpty() -> IconButton(
                                        onClick = onClearStart,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.cd_map_clear_start),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    else -> IconButton(onClick = onMyLocation, enabled = !state.isLocating) {
                                        if (state.isLocating) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.MyLocation,
                                                contentDescription = stringResource(R.string.cd_map_my_location),
                                            )
                                        }
                                    }
                                }
                            },
                        )

                        state.routeStats?.let { stats ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RouteStatColumn(
                                        label = stringResource(R.string.map_distance),
                                        value = formatDistanceKm(stats.distanceMeters),
                                    )
                                    Box(
                                        Modifier
                                            .width(1.dp)
                                            .height(34.dp)
                                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)),
                                    )
                                    RouteStatColumn(
                                        label = stringResource(R.string.map_duration),
                                        value = formatRouteDuration(stats.durationSeconds),
                                    )
                                    Box(
                                        Modifier
                                            .width(1.dp)
                                            .height(34.dp)
                                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)),
                                    )
                                    RouteStatColumn(
                                        label = stringResource(R.string.map_etc),
                                        value = stats.completionTimeLabel,
                                    )
                                }
                            }
                        }

                        if (state.routeCoordinates.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onOpenSaveDialog,
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.map_save_route))
                                }
                                OutlinedButton(
                                    onClick = onClearRoute,
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = stringResource(R.string.map_clear),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onShowCustomerList(true) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.List,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.cd_map_customer_list))
                            }
                            OutlinedButton(
                                onClick = { onShowSavedRoutes(true) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.map_saved_routes))
                            }
                        }
                    }
                }
            }
        }
        }
        if (locationPickMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = bottomInset + 12.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val picked = state.pickedCoordinate
                    Text(
                        text = if (picked != null) {
                            stringResource(
                                R.string.map_start_coords,
                                picked.latitude,
                                picked.longitude,
                            )
                        } else {
                            stringResource(R.string.map_pick_tap_hint)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onLocationPickExit,
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                        ) {
                            Text(stringResource(R.string.map_cancel))
                        }
                        Button(
                            onClick = {
                                picked?.let { onLocationPicked(it.latitude, it.longitude) }
                            },
                            enabled = picked != null,
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                        ) {
                            Text(stringResource(R.string.map_pick_use))
                        }
                    }
                }
            }
        }

        }
    }
    }

    CustomerListSheet(
            show = state.showCustomerList,
            state = state,
            onToggleCustomer = onToggleCustomer,
            onSelectAllFiltered = onSelectAllFiltered,
            onDeselectAll = onDeselectAll,
            onDismiss = { onShowCustomerList(false) },
        )

    SavedRoutesSheet(
            show = state.showSavedRoutes,
            routes = state.savedRoutes,
            onLoad = onLoadRoute,
            onDelete = onDeleteSavedRoute,
            onDismiss = { onShowSavedRoutes(false) },
        )

    if (state.showSaveDialog) {
        SaveRouteDialog(
            name = state.saveName,
            isSaving = state.isSavingRoute,
            onNameChange = onSaveNameChange,
            onDismiss = onDismissSaveDialog,
            onSave = onSaveRoute,
        )
    }
}

@Composable
private fun RouteStatColumn(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerListSheet(
    show: Boolean,
    state: MapUiState,
    onToggleCustomer: (String) -> Unit,
    onSelectAllFiltered: () -> Unit,
    onDeselectAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    CourierModalBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.map_customer_list_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.map_selected_count, state.selectedIds.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.map_cancel),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onSelectAllFiltered) {
                    Text(stringResource(R.string.map_select_all))
                }
                TextButton(onClick = onDeselectAll) {
                    Text(stringResource(R.string.map_select_none))
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.filteredCustomers, key = { it.customer.id }) { item ->
                    val selected = item.customer.id in state.selectedIds
                    val orderIndex = state.routeOrderIds.indexOf(item.customer.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleCustomer(item.customer.id) }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { onToggleCustomer(item.customer.id) },
                        )
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (orderIndex >= 0) {
                                        (orderIndex + 1).toString()
                                    } else {
                                        item.customer.name.firstOrNull()?.uppercase() ?: "?"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = item.customer.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.customer.address.isNotBlank()) {
                                Text(
                                    text = item.customer.address,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (orderIndex >= 0) {
                                Text(
                                    text = stringResource(R.string.map_route_order, orderIndex + 1),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedRoutesSheet(
    show: Boolean,
    routes: List<SavedRouteEntity>,
    onLoad: (SavedRouteEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    CourierModalBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.map_saved_routes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = routes.size.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.map_cancel),
                    )
                }
            }
            if (routes.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.map_no_saved_routes),
                    body = "",
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(routes, key = { it.id }) { route ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLoad(route) }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = route.name.firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = route.name.ifBlank { "Untitled" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = route.createdAt?.let { formatSavedRouteDate(it) } ?: "-",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.cd_map_load_route),
                            )
                            IconButton(onClick = { onDelete(route.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.cd_map_delete_route),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveRouteDialog(
    name: String,
    isSaving: Boolean,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
        title = { Text(stringResource(R.string.map_save_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.map_save_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(stringResource(R.string.map_save_name_label)) },
                    placeholder = { Text(stringResource(R.string.map_save_name_hint)) },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !isSaving,
                onClick = onSave,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.map_save_action))
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss,
            ) {
                Text(stringResource(R.string.map_cancel))
            }
        },
    )
}

private class MapHolder(val mapView: MapView) {
    var map: MapLibreMap? = null
    var styleReady: Boolean = false
    var lastCameraNonce: Long = -1L
    var lastCustomersKey: String? = null
    var lastRouteKey: String? = null
    var lastStartKey: String? = null
    var lastHistoryKey: String? = null
    var lastRouteSegmentsKey: String? = null
    var lastRouteColor: Int? = null
    var pendingRouteColor: Int = Color.parseColor("#2563EB")
    var onCustomerTap: (String) -> Unit = {}
    var onHistoryPinTap: ((String) -> Unit)? = null
    var onMapTapCoordinate: ((RouteCoordinate) -> Unit)? = null
    var onCustomerPinTap: ((String) -> Unit)? = null
    var onMapEmptyTap: (() -> Unit)? = null
    var pendingHistoryPins: List<TimelineHistoryPin> = emptyList()
    var pendingRouteSegments: List<List<RouteCoordinate>> = emptyList()
    var pendingCustomers: List<MapCustomer> = emptyList()
    var pendingSelectedIds: Set<String> = emptySet()
    var pendingStart: RouteCoordinate? = null
    var pendingRoute: List<RouteCoordinate> = emptyList()
    var pendingCameraRequest: MapCameraRequest? = null
}

@Composable
private fun CourierMapView(
    customers: List<MapCustomer>,
    selectedIds: Set<String>,
    start: RouteCoordinate?,
    route: List<RouteCoordinate>,
    cameraRequest: MapCameraRequest?,
    onCustomerTap: (String) -> Unit,
    modifier: Modifier = Modifier,
    onMapTapCoordinate: ((RouteCoordinate) -> Unit)? = null,
    onCustomerPinTap: ((String) -> Unit)? = null,
    onMapEmptyTap: (() -> Unit)? = null,
    // Map History mode: numbered pins + per-leg road segments. When
    // routeSegments is non-empty it replaces the single planner route.
    routeSegments: List<List<RouteCoordinate>> = emptyList(),
    historyPins: List<TimelineHistoryPin> = emptyList(),
    onHistoryPinTap: ((String) -> Unit)? = null,
    // Route line color (theme primary from Map History; planner uses
    // the soft default). Applied to the route layer in updateMapData.
    routeColor: ComposeColor = ComposeColor(0xFF2563EB),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val holder = remember {
        runCatching { MapLibre.getInstance(context.applicationContext) }
        val mapView = MapView(context)
        mapView.onCreate(Bundle())
        MapHolder(mapView).also { created ->
            created.pendingCustomers = customers
            created.pendingSelectedIds = selectedIds
            created.pendingStart = start
            created.pendingRoute = route
            created.pendingRouteSegments = routeSegments
            created.pendingRouteColor = routeColor.toArgb()
            created.pendingHistoryPins = historyPins
            created.pendingCameraRequest = cameraRequest
            mapView.getMapAsync { map ->
                created.map = map
                map.uiSettings.setCompassEnabled(true)
                map.uiSettings.setAttributionEnabled(true)
                map.setMinZoomPreference(3.0)
                map.setMaxZoomPreference(19.0)
                map.addOnMapClickListener { latLng ->
                    created.onMapTapCoordinate?.let { onTap ->
                        onTap(RouteCoordinate(latitude = latLng.latitude, longitude = latLng.longitude))
                        return@addOnMapClickListener true
                    }
                    val screenPoint: PointF = map.projection.toScreenLocation(latLng)
                    val historyTap = created.onHistoryPinTap
                    if (historyTap != null) {
                        val layerIds = listOf(
                            "delivered", "returned", "rescheduled", "pending",
                        ).map { HISTORY_LAYER_PREFIX + it }
                        val historyFeatures = runCatching {
                            map.queryRenderedFeatures(screenPoint, *layerIds.toTypedArray())
                        }.getOrDefault(emptyList())
                        val pinKey = historyFeatures.firstOrNull()
                            ?.getStringProperty("pinKey")
                        if (!pinKey.isNullOrBlank()) {
                            historyTap(pinKey)
                            return@addOnMapClickListener true
                        }
                    }
                    val clusterFeatures = runCatching {
                        map.queryRenderedFeatures(screenPoint, CLUSTER_LAYER)
                    }.getOrDefault(emptyList())
                    if (clusterFeatures.isNotEmpty()) {
                        val source = map.style?.getSourceAs<GeoJsonSource>(CUSTOMERS_SOURCE)
                        val expansionZoom = runCatching {
                            source?.getClusterExpansionZoom(clusterFeatures.first())
                        }.getOrNull()
                        val nextZoom = (expansionZoom?.toDouble()
                            ?: (map.cameraPosition.zoom + 2.0)).coerceAtMost(16.0)
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, nextZoom))
                        return@addOnMapClickListener true
                    }
                    val features = runCatching {
                        map.queryRenderedFeatures(screenPoint, SELECTED_LAYER, UNSELECTED_LAYER)
                    }.getOrDefault(emptyList())
                    val feature = features.firstOrNull() ?: run {
                        created.onMapEmptyTap?.invoke()
                        return@addOnMapClickListener false
                    }
                    val customerId = feature.getStringProperty("customerId")
                        ?: feature.properties()?.get("customerId")?.takeIf { it.isJsonPrimitive }?.asString
                    if (customerId.isNullOrBlank()) {
                        false
                    } else {
                        val pinTap = created.onCustomerPinTap
                        if (pinTap != null) {
                            pinTap(customerId)
                        } else {
                            created.onCustomerTap(customerId)
                        }
                        true
                    }
                }
                map.setStyle(Style.Builder().fromJson(MAP_STYLE_JSON)) { style ->
                    addCourierLayers(style)
                    created.styleReady = true
                    updateMapData(
                        created,
                        created.pendingCustomers,
                        created.pendingSelectedIds,
                        created.pendingStart,
                        created.pendingRoute,
                        created.pendingRouteSegments,
                        created.pendingHistoryPins,
                        created.pendingRouteColor,
                    )
                    val request = created.pendingCameraRequest
                    if (request != null) {
                        applyCameraRequest(created, map, request)
                    } else if (created.lastCameraNonce < 0L) {
                        val initialPoints = created.pendingRoute.ifEmpty {
                            val segmentPoints = created.pendingRouteSegments.flatten()
                            if (segmentPoints.isNotEmpty()) {
                                segmentPoints
                            } else if (created.pendingHistoryPins.isNotEmpty()) {
                                created.pendingHistoryPins.map { it.coordinate }
                            } else {
                                created.pendingCustomers.map { it.coordinate }
                            }
                        }
                        if (initialPoints.isNotEmpty()) {
                            fitCamera(map, initialPoints)
                        } else {
                            map.moveCamera(
                                CameraUpdateFactory.newLatLngZoom(LatLng(-6.2088, 106.8456), 11.0),
                            )
                        }
                        created.lastCameraNonce = 0L
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, holder.mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> holder.mapView.onStart()
                Lifecycle.Event.ON_RESUME -> holder.mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> holder.mapView.onPause()
                Lifecycle.Event.ON_STOP -> holder.mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> holder.mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { holder.mapView.onDestroy() }
        }
    }

    AndroidView(
        factory = { holder.mapView },
        modifier = modifier,
        update = { _ ->
            holder.onCustomerTap = onCustomerTap
            holder.onMapTapCoordinate = onMapTapCoordinate
            holder.onCustomerPinTap = onCustomerPinTap
            holder.onMapEmptyTap = onMapEmptyTap
            holder.onHistoryPinTap = onHistoryPinTap
            holder.pendingCustomers = customers
            holder.pendingSelectedIds = selectedIds
            holder.pendingStart = start
            holder.pendingRoute = route
            holder.pendingRouteSegments = routeSegments
            holder.pendingRouteColor = routeColor.toArgb()
            holder.pendingHistoryPins = historyPins
            holder.pendingCameraRequest = cameraRequest
            val map = holder.map
            if (map != null && holder.styleReady) {
                updateMapData(
                    holder, customers, selectedIds, start, route,
                    routeSegments, historyPins, holder.pendingRouteColor,
                )
                cameraRequest?.let { request -> applyCameraRequest(holder, map, request) }
            }
        },
    )
}

private fun addCourierLayers(style: Style) {
    if (style.getSource(CUSTOMERS_SOURCE) == null) {
        style.addSource(
            GeoJsonSource(
                CUSTOMERS_SOURCE,
                FeatureCollection.fromFeatures(emptyList()),
                GeoJsonOptions().withCluster(true).withClusterMaxZoom(14).withClusterRadius(56),
            ),
        )
    }
    if (style.getSource(SELECTED_SOURCE) == null) {
        style.addSource(
            GeoJsonSource(SELECTED_SOURCE, FeatureCollection.fromFeatures(emptyList())),
        )
    }
    if (style.getSource(START_SOURCE) == null) {
        style.addSource(
            GeoJsonSource(START_SOURCE, FeatureCollection.fromFeatures(emptyList())),
        )
    }
    if (style.getSource(ROUTE_SOURCE) == null) {
        style.addSource(
            GeoJsonSource(ROUTE_SOURCE, FeatureCollection.fromFeatures(emptyList())),
        )
    }
    if (style.getLayer(ROUTE_CASING_LAYER) == null) {
        // Pale casing under the route line so it separates cleanly
        // from light OSM roads/fields.
        style.addLayer(
            LineLayer(ROUTE_CASING_LAYER, ROUTE_SOURCE).withProperties(
                PropertyFactory.lineColor(Color.WHITE),
                PropertyFactory.lineWidth(9f),
                PropertyFactory.lineOpacity(0.55f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }
    if (style.getLayer(ROUTE_LAYER) == null) {
        style.addLayer(
            LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                PropertyFactory.lineColor(Color.parseColor("#2563EB")),
                PropertyFactory.lineWidth(5.5f),
                PropertyFactory.lineOpacity(0.9f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }
    if (style.getLayer(UNSELECTED_LAYER) == null) {
        val layer = CircleLayer(UNSELECTED_LAYER, CUSTOMERS_SOURCE)
        layer.setFilter(Expression.all(Expression.eq(Expression.get("selected"), false), Expression.eq(Expression.has("point_count"), false)))
        layer.withProperties(
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleColor(Color.parseColor("#9CA3AF")),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleStrokeColor(Color.WHITE),
        )
        style.addLayer(layer)
    }
    if (style.getLayer(SELECTED_LAYER) == null) {
        val layer = CircleLayer(SELECTED_LAYER, SELECTED_SOURCE)
        layer.withProperties(
            PropertyFactory.circleRadius(11f),
            PropertyFactory.circleColor(Color.parseColor("#0A2FFF")),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(Color.WHITE),
        )
        style.addLayer(layer)
    }
    if (style.getLayer(CLUSTER_LAYER) == null) {
        val layer = CircleLayer(CLUSTER_LAYER, CUSTOMERS_SOURCE)
        layer.setFilter(Expression.eq(Expression.has("point_count"), true))
        layer.withProperties(
            PropertyFactory.circleRadius(19f),
            PropertyFactory.circleColor(Color.parseColor("#2563EB")),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(Color.WHITE),
        )
        style.addLayer(layer)
    }
    if (style.getLayer(CLUSTER_COUNT_LAYER) == null) {
        val layer = SymbolLayer(CLUSTER_COUNT_LAYER, CUSTOMERS_SOURCE)
        layer.setFilter(Expression.eq(Expression.has("point_count"), true))
        layer.withProperties(
            PropertyFactory.textField(Expression.get("point_count_abbreviated")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textColor(Color.WHITE),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true),
        )
        style.addLayer(layer)
    }
    if (style.getLayer(START_LAYER) == null) {
        style.addLayer(
            CircleLayer(START_LAYER, START_SOURCE).withProperties(
                PropertyFactory.circleRadius(11f),
                PropertyFactory.circleColor(Color.parseColor("#16A34A")),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor(Color.WHITE),
            ),
        )
    }
    // Map History numbered pins: one circle layer per status (color is
    // a layer constant, no data-driven expression needed) under a
    // shared number-text layer.
    if (style.getSource(HISTORY_SOURCE) == null) {
        style.addSource(
            GeoJsonSource(
                HISTORY_SOURCE,
                FeatureCollection.fromFeatures(emptyList()),
            ),
        )
    }
    val historyColors = listOf(
        "delivered" to "#16A34A",
        "returned" to "#DC2626",
        "rescheduled" to "#D97706",
        "pending" to "#9CA3AF",
    )
    historyColors.forEach { (status, hex) ->
        val layerId = HISTORY_LAYER_PREFIX + status
        if (style.getLayer(layerId) == null) {
            val layer = CircleLayer(layerId, HISTORY_SOURCE)
            layer.setFilter(Expression.eq(Expression.get("status"), status))
            layer.withProperties(
                PropertyFactory.circleRadius(11.5f),
                PropertyFactory.circleColor(Color.parseColor(hex)),
                PropertyFactory.circleStrokeWidth(2.5f),
                PropertyFactory.circleStrokeColor(Color.WHITE),
            )
            style.addLayer(layer)
        }
    }
    if (style.getLayer(HISTORY_TEXT_LAYER) == null) {
        style.addLayer(
            SymbolLayer(HISTORY_TEXT_LAYER, HISTORY_SOURCE).withProperties(
                PropertyFactory.textField(Expression.get("label")),
                PropertyFactory.textSize(10f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true),
            ),
        )
    }
}

private fun updateMapData(
    holder: MapHolder,
    customers: List<MapCustomer>,
    selectedIds: Set<String>,
    start: RouteCoordinate?,
    route: List<RouteCoordinate>,
    routeSegments: List<List<RouteCoordinate>> = emptyList(),
    historyPins: List<TimelineHistoryPin> = emptyList(),
    routeColor: Int = Color.parseColor("#2563EB"),
) {
    val style = holder.map?.style ?: return

    if (holder.lastRouteColor != routeColor) {
        holder.lastRouteColor = routeColor
        (style.getLayer(ROUTE_LAYER) as? LineLayer)?.withProperties(
            PropertyFactory.lineColor(routeColor),
        )
    }

    val customersKey = customers.joinToString(separator = ";") { item ->
        "${item.customer.id}:${item.customer.id in selectedIds}"
    }
    if (customersKey != holder.lastCustomersKey) {
        holder.lastCustomersKey = customersKey
        // Selected stops live in their own unclustered source so they stay
        // visible/tappable even inside a cluster bubble; the clustered
        // source only carries unselected customers.
        fun featureFor(item: MapCustomer): Feature {
            val feature = Feature.fromGeometry(
                Point.fromLngLat(item.coordinate.longitude, item.coordinate.latitude),
            )
            feature.addStringProperty("customerId", item.customer.id)
            return feature
        }
        val unselectedFeatures = customers
            .filter { it.customer.id !in selectedIds }
            .map { item ->
                featureFor(item).also { it.addBooleanProperty("selected", false) }
            }
        val selectedFeatures = customers
            .filter { it.customer.id in selectedIds }
            .map { item ->
                featureFor(item).also { it.addBooleanProperty("selected", true) }
            }
        style.getSourceAs<GeoJsonSource>(CUSTOMERS_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(unselectedFeatures),
        )
        style.getSourceAs<GeoJsonSource>(SELECTED_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(selectedFeatures),
        )
    }

    val startKey = start?.let { "${it.latitude},${it.longitude}" } ?: ""
    if (startKey != holder.lastStartKey) {
        holder.lastStartKey = startKey
        val collection = if (start == null) {
            FeatureCollection.fromFeatures(emptyList())
        } else {
            val feature = Feature.fromGeometry(
                Point.fromLngLat(start.longitude, start.latitude),
            )
            feature.addStringProperty("kind", "start")
            FeatureCollection.fromFeature(feature)
        }
        style.getSourceAs<GeoJsonSource>(START_SOURCE)?.setGeoJson(collection)
    }

    // History mode: each successful road leg is its own feature, so
    // legs without a road leave a visible cut between numbered pins.
    val segmentsKey = routeSegments.joinToString(separator = ";") { segment ->
        segment.joinToString(separator = ",") { "${it.latitude},${it.longitude}" }
    }
    if (routeSegments.isEmpty() && historyPins.isNotEmpty() &&
        holder.lastRouteSegmentsKey != null && holder.lastRouteSegmentsKey != ""
    ) {
        // History reload (retry): clear stale leg features while the
        // new fetch is still running.
        holder.lastRouteSegmentsKey = ""
        style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(emptyList()),
        )
    } else if (routeSegments.isNotEmpty()) {
        if (segmentsKey != holder.lastRouteSegmentsKey) {
            holder.lastRouteSegmentsKey = segmentsKey
            val features = routeSegments
                .filter { it.size >= 2 }
                .map { segment ->
                    Feature.fromGeometry(
                        LineString.fromLngLats(
                            segment.map { Point.fromLngLat(it.longitude, it.latitude) },
                        ),
                    )
                }
            style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE)?.setGeoJson(
                FeatureCollection.fromFeatures(features),
            )
        }
    } else {
        val routeKey = route.joinToString(separator = ";") { "${it.latitude},${it.longitude}" }
        if (routeKey != holder.lastRouteKey) {
            holder.lastRouteKey = routeKey
            val collection = if (route.size < 2) {
                FeatureCollection.fromFeatures(emptyList())
            } else {
                val feature = Feature.fromGeometry(
                    LineString.fromLngLats(
                        route.map { Point.fromLngLat(it.longitude, it.latitude) },
                    ),
                )
                FeatureCollection.fromFeature(feature)
            }
            style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE)?.setGeoJson(collection)
        }
    }

    val historyKey = historyPins.joinToString(separator = ";") {
        "${it.key}:${it.label}:${it.status}"
    }
    if (historyKey != holder.lastHistoryKey) {
        holder.lastHistoryKey = historyKey
        val features = historyPins.map { pin ->
            Feature.fromGeometry(
                Point.fromLngLat(pin.coordinate.longitude, pin.coordinate.latitude),
            ).also { feature ->
                feature.addStringProperty("pinKey", pin.key)
                feature.addStringProperty("label", pin.label)
                feature.addStringProperty("status", pin.status)
            }
        }
        style.getSourceAs<GeoJsonSource>(HISTORY_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(features),
        )
    }
}

private fun applyCameraRequest(holder: MapHolder, map: MapLibreMap, request: MapCameraRequest) {
    if (request.nonce == holder.lastCameraNonce) return
    holder.lastCameraNonce = request.nonce
    when (request) {
        is MapCameraRequest.Center -> map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(request.point.latitude, request.point.longitude),
                15.0,
            ),
        )
        is MapCameraRequest.Fit -> fitCamera(map, request.points)
    }
}

private fun fitCamera(map: MapLibreMap, points: List<RouteCoordinate>) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        val point = points.first()
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(point.latitude, point.longitude), 15.0),
        )
        return
    }
    var minLat = points.first().latitude
    var maxLat = points.first().latitude
    var minLng = points.first().longitude
    var maxLng = points.first().longitude
    points.forEach { point ->
        minLat = min(minLat, point.latitude)
        maxLat = max(maxLat, point.latitude)
        minLng = min(minLng, point.longitude)
        maxLng = max(maxLng, point.longitude)
    }
    if (minLat == maxLat) {
        minLat -= 0.01
        maxLat += 0.01
    }
    if (minLng == maxLng) {
        minLng -= 0.01
        maxLng += 0.01
    }
    val bounds = LatLngBounds.Builder()
        .include(LatLng(maxLat, maxLng))
        .include(LatLng(minLat, minLng))
        .build()
    map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 64))
}

private fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

// Delegates to the shared fetcher in core:data.
private fun fetchCurrentLocation(
    context: Context,
    onFound: (RouteCoordinate) -> Unit,
    onError: () -> Unit,
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
        CurrentLocationFetcher.fetch(context).fold(
            onSuccess = { (lat, lng) -> onFound(RouteCoordinate(latitude = lat, longitude = lng)) },
            onFailure = { onError() },
        )
    }
}

private val SAVED_ROUTE_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

private fun formatSavedRouteDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(SAVED_ROUTE_DATE_FORMATTER)

private fun formatDistanceKm(meters: Double): String {
    val km = meters / 1000.0
    return String.format(Locale.getDefault(), "%.1f km", km)
}

private fun formatRouteDuration(totalSeconds: Double): String {
    val seconds = totalSeconds.toLong().coerceAtLeast(0L)
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
