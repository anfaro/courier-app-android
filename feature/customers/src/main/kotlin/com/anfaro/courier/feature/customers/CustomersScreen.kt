package com.anfaro.courier.feature.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import java.text.NumberFormat
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.data.util.StagedPhotos
import com.anfaro.courier.core.data.util.LocationPickStore
import com.anfaro.courier.core.data.util.CurrentLocationFetcher
import com.anfaro.courier.core.designsystem.components.HousePhotoField
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import com.anfaro.courier.core.designsystem.components.SkeletonRows
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import com.anfaro.courier.core.designsystem.components.CourierSearchField
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CustomersRoute(
    onCustomerDetailOpen: (Boolean) -> Unit = {},
    detailOriginClusterId: String? = null,
    onReturnToCluster: (String) -> Unit = {},
    openCustomerId: String? = null,
    onOpenCustomerConsumed: () -> Unit = {},
    openNewCustomer: Boolean = false,
    onOpenNewCustomerConsumed: () -> Unit = {},
    onOpenCluster: (String) -> Unit = {},
    onOpenSession: (String) -> Unit = {},
    onPickLocationOnMap: () -> Unit = {},
    onOpenRoutePlanner: () -> Unit = {},
    viewModel: CustomersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val visits by viewModel.visits.collectAsStateWithLifecycle()
    val activeVisit by viewModel.activeVisit.collectAsStateWithLifecycle()
    val detail by viewModel.detailState.collectAsStateWithLifecycle()
    val deliveryHistory by viewModel.deliveryHistoryState.collectAsStateWithLifecycle()
    var showDeliveryHistory by remember { mutableStateOf(false) }
    val predictiveBack = remember { androidx.compose.animation.core.Animatable(0f) }
    var predictiveCompleted by remember { mutableStateOf(false) }
    // Back from a customer opened via a cluster detail returns to
    // that cluster detail; otherwise it closes to the customers list.
    val handleDetailBack: () -> Unit = {
        val origin = detailOriginClusterId
        if (origin != null) {
            onReturnToCluster(origin)
        } else {
            viewModel.closeCustomerDetails()
        }
    }
    PredictiveBackHandler(enabled = detail != null) { progress ->
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            if (showDeliveryHistory) {
                showDeliveryHistory = false
            } else {
                handleDetailBack()
            }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(180))
            throw e
        }
    }
    LaunchedEffect(detail?.customer?.id, showDeliveryHistory) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(220))
        }
    }
    LaunchedEffect(detail?.customer?.id) {
        showDeliveryHistory = false
    }

    LaunchedEffect(openCustomerId) {
        if (!openCustomerId.isNullOrBlank()) {
            viewModel.openCustomerDetails(openCustomerId)
            onOpenCustomerConsumed()
        }
    }

    LaunchedEffect(openNewCustomer) {
        if (openNewCustomer) {
            viewModel.openNewCustomer()
            onOpenNewCustomerConsumed()
        }
    }

    val detailState = detail
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onCustomerDetailOpen(false) }
    }
    // Retained snapshot so the outgoing detail keeps rendering its
    // customer during the exit transition after detailState clears.
    var shownDetail by remember { mutableStateOf(detail) }
    SideEffect { if (detail != null) shownDetail = detail }
    val effectiveDetail = detail ?: shownDetail
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expandedTwoPane = maxWidth >= 840.dp && detailState != null
        LaunchedEffect(detailState?.customer?.id, expandedTwoPane) {
            onCustomerDetailOpen(detailState != null && !expandedTwoPane)
        }
        if (expandedTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.42f)) {
                    val isSyncingList by viewModel.isSyncing.collectAsStateWithLifecycle()
                    CustomersScreen(
                        state = state,
                        onQueryChange = viewModel::onQueryChange,
                        onClusterFilterToggle = viewModel::onClusterFilterToggle,
                        onQuickFilterChange = viewModel::onQuickFilterChange,
                        onSortChange = viewModel::onSortChange,
                        onAddCustomer = viewModel::openNewCustomer,
                        onEditCustomer = viewModel::openCustomer,
                        onOpenCustomer = viewModel::openCustomerDetails,
                        onOpenRoutePlanner = onOpenRoutePlanner,
                        isRefreshing = isSyncingList,
                        onRefresh = viewModel::refreshSync,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(LocalCourierTokens.current.cardBorder.copy(alpha = 0.6f)),
                )
                Box(modifier = Modifier.weight(0.58f)) {
                    if (showDeliveryHistory) {
                        CustomerDeliveryHistoryScreen(
                            state = deliveryHistory,
                            onBack = { showDeliveryHistory = false },
                            onOpenSession = onOpenSession,
                            onPresetChange = viewModel::setHistoryPreset,
                            onCustomRange = viewModel::setHistoryCustomRange,
                            onClearFilter = viewModel::clearHistoryFilter,
                            modifier = Modifier.fillMaxSize().graphicsLayer { val pr = predictiveBack.value; alpha = 1f - 0.15f * pr; scaleX = 1f - 0.06f * pr; scaleY = 1f - 0.06f * pr },
                        )
                    } else {
                    CustomerDetailScreen(
                        detail = detailState!!,
                        onBack = handleDetailBack,
                        onEdit = { viewModel.openCustomer(detailState.customer.id) },
                        onShare = { onResult ->
                            viewModel.shareCustomerLink(detailState.customer.id, onResult)
                        },
                        onOpenCluster = onOpenCluster,
                        onOpenSession = onOpenSession,
                        onCheckOut = viewModel::checkOut,
                        onOpenDeliveryHistory = { showDeliveryHistory = true },
                    )
                    }
                }
            }
        } else {
            val destination = when {
                showDeliveryHistory -> "history"
                detailState != null || openCustomerId != null -> "detail"
                else -> "list"
            }
            AnimatedContent(
                targetState = destination,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Match the session-detail predictive-back language:
                        // the whole detail incl. its custom app bar scales
                        // down slightly instead of sliding down.
                        val prog = predictiveBack.value
                        alpha = 1f - 0.15f * prog
                        scaleX = 1f - 0.06f * prog
                        scaleY = 1f - 0.06f * prog
                    },
                transitionSpec = {
                    val emphasized = CourierMotion.emphasized<androidx.compose.ui.unit.IntOffset>()
                    when {
                        predictiveCompleted ->
                            fadeIn(animationSpec = tween(200)) togetherWith
                                fadeOut(animationSpec = tween(200))

                        targetState == "detail" && initialState == "list" ->
                            (slideInVertically(emphasized) { it } +
                                fadeIn(animationSpec = tween(220))) togetherWith
                                fadeOut(animationSpec = tween(180))

                        targetState == "history" && initialState == "detail" ->
                            (slideInVertically(emphasized) { it } +
                                fadeIn(animationSpec = tween(220))) togetherWith
                                fadeOut(animationSpec = tween(180))

                        targetState == "list" && initialState == "detail" ->
                            fadeIn(animationSpec = tween(180)) togetherWith
                                (slideOutVertically(emphasized) { it } +
                                    fadeOut(animationSpec = tween(220)))

                        targetState == "detail" && initialState == "history" ->
                            fadeIn(animationSpec = tween(180)) togetherWith
                                (slideOutVertically(emphasized) { it } +
                                    fadeOut(animationSpec = tween(220)))

                        else ->
                            fadeIn(animationSpec = tween(180)) togetherWith
                                fadeOut(animationSpec = tween(180))
                    }
                },
                label = "customers-route",
            ) { current ->
                when (current) {
                    "history" -> CustomerDeliveryHistoryScreen(
                        state = deliveryHistory,
                        onBack = { showDeliveryHistory = false },
                        onOpenSession = onOpenSession,
                        onPresetChange = viewModel::setHistoryPreset,
                        onCustomRange = viewModel::setHistoryCustomRange,
                        onClearFilter = viewModel::clearHistoryFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                    "detail" -> {
                        val detail = effectiveDetail
                        if (detail != null) {
                            CustomerDetailScreen(
                                detail = detail,
                                onBack = handleDetailBack,
                                onEdit = { viewModel.openCustomer(detail.customer.id) },
                                onShare = { onResult ->
                                    viewModel.shareCustomerLink(detail.customer.id, onResult)
                                },
                                onOpenCluster = onOpenCluster,
                                onOpenSession = onOpenSession,
                                onCheckOut = viewModel::checkOut,
                                onOpenDeliveryHistory = { showDeliveryHistory = true },
                            )
                        } else {
                            // VM detail not resolved yet (opened via a
                            // pending id): keep the list as placeholder
                            // inside the entering destination so no
                            // list flash precedes the detail.
                            val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
                            CustomersScreen(
                                state = state,
                                onQueryChange = viewModel::onQueryChange,
                                onClusterFilterToggle = viewModel::onClusterFilterToggle,
                                onQuickFilterChange = viewModel::onQuickFilterChange,
                                onSortChange = viewModel::onSortChange,
                                onAddCustomer = viewModel::openNewCustomer,
                                onEditCustomer = viewModel::openCustomer,
                                onOpenCustomer = viewModel::openCustomerDetails,
                                onOpenRoutePlanner = onOpenRoutePlanner,
                                isRefreshing = isSyncing,
                                onRefresh = viewModel::refreshSync,
                            )
                        }
                    }
                    else -> {
                        val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
                        CustomersScreen(
                            state = state,
                            onQueryChange = viewModel::onQueryChange,
                            onClusterFilterToggle = viewModel::onClusterFilterToggle,
                            onQuickFilterChange = viewModel::onQuickFilterChange,
                            onSortChange = viewModel::onSortChange,
                            onAddCustomer = viewModel::openNewCustomer,
                            onEditCustomer = viewModel::openCustomer,
                            onOpenCustomer = viewModel::openCustomerDetails,
                            onOpenRoutePlanner = onOpenRoutePlanner,
                            isRefreshing = isSyncing,
                            onRefresh = viewModel::refreshSync,
                        )
                    }
                }
            }
        }
    }

    CustomerEditorDialog(
            state = editor,
            clusters = state.clusters,
            visits = visits,
            activeVisit = activeVisit,
            onDismiss = viewModel::dismissEditor,
            onNameChange = viewModel::onNameChange,
            onPhoneChange = viewModel::onPhoneChange,
            onAddressChange = viewModel::onAddressChange,
            onLandmarkChange = viewModel::onLandmarkChange,
            onAccessInfoChange = viewModel::onAccessInfoChange,
            onNotesChange = viewModel::onNotesChange,
            onToggleCluster = viewModel::toggleClusterSelection,
            onCheckIn = viewModel::checkIn,
            onCheckOut = viewModel::checkOut,
            onSave = viewModel::saveCustomer,
            onDelete = viewModel::deleteCustomer,
            onLatitudeChange = viewModel::onLatitudeChange,
            onLongitudeChange = viewModel::onLongitudeChange,
            onLocationCaptured = viewModel::onLocationCaptured,
            onClearLocation = viewModel::onClearLocation,
            onPickLocationOnMap = onPickLocationOnMap,
            onAddEditorPhoto = viewModel::addEditorPhoto,
            onRemoveEditorPhoto = viewModel::removeEditorPhoto,
        )

    val notifyRoute = rememberCourierNotifier()
    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            notifyRoute(text)
            viewModel.dismissMessage()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    state: CustomersUiState,
    onQueryChange: (String) -> Unit,
    onClusterFilterToggle: (String?) -> Unit,
    onQuickFilterChange: (CustomerQuickFilter) -> Unit,
    onSortChange: (CustomerSort) -> Unit,
    onAddCustomer: () -> Unit,
    onEditCustomer: (String) -> Unit,
    onOpenCustomer: (String) -> Unit = onEditCustomer,
    onOpenRoutePlanner: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val pullRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CourierSearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.customer_search_hint),
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = LocalCourierTokens.current.cardBg,
                contentColor = LocalCourierTokens.current.textSecondary,
                border = BorderStroke(1.dp, LocalCourierTokens.current.cardBorder),
                shadowElevation = 1.dp,
            ) {
                IconButton(onClick = { showFilterSheet = true }) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = stringResource(R.string.cd_customer_filter),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val customersReveal = rememberPagedReveal(resetKey = listOf(state.query, state.quickFilter, state.sort, state.selectedClusterId))
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .pullToRefresh(isRefreshing, pullRefreshState, onRefresh = onRefresh),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = stringResource(R.string.customer_db_title),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(24f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-0.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.customer_db_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(13.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CustomerStatCard(
                                count = state.totalCount,
                                label = stringResource(R.string.customer_stat_total),
                                container = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            CustomerStatCard(
                                count = state.pinnedCount,
                                label = stringResource(R.string.customer_stat_pinned),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                icon = Icons.Outlined.Place,
                                modifier = Modifier.weight(1f),
                            )
                            CustomerStatCard(
                                count = state.visitedCount,
                                label = stringResource(R.string.customer_stat_visited),
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                labelColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                                icon = Icons.Outlined.Check,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenRoutePlanner,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.customer_route_planner),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
                item {
                    Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            item {
                                CustomerClusterChip(
                                    label = stringResource(R.string.customer_filter_all),
                                    count = null,
                                    selected = state.selectedClusterId == null,
                                    onClick = { onClusterFilterToggle(null) },
                                )
                            }
                            items(state.clusters, key = { it.id }) { cluster ->
                                CustomerClusterChip(
                                    label = cluster.name,
                                    count = state.clusterCounts[cluster.id] ?: 0,
                                    selected = state.selectedClusterId == cluster.id,
                                    onClick = { onClusterFilterToggle(cluster.id) },
                                )
                            }
                        }
                    }
                }
                if (state.customers.isEmpty()) {
                    item {
                        CourierCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            EmptyState(
                                title = stringResource(R.string.customer_empty_title),
                                body = stringResource(R.string.customer_empty_body),
                            )
                        }
                    }
                } else {
                    itemsIndexed(state.customers.take(customersReveal.visibleCount), key = { _, item -> item.customer.id }) { index, item ->
                        CustomerCard(
                            modifier = Modifier.animateItem().staggeredEnter(index),
                            item = item,
                            onClick = { onOpenCustomer(item.customer.id) },
                            onEditClick = { onEditCustomer(item.customer.id) },
                        )
                    }
                    if (customersReveal.visibleCount < state.customers.size) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                PagedLoadMoreFooter(hasMore = true, onLoadMore = customersReveal::loadMore)
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = onAddCustomer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
                    .size(64.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = stringResource(R.string.customer_add),
                )
            }
        }
    }

    CustomerFilterSheet(
            show = showFilterSheet,
            state = state,
            onQuickFilterChange = onQuickFilterChange,
            onSortChange = onSortChange,
            onClusterFilterToggle = onClusterFilterToggle,
            onDismiss = { showFilterSheet = false },
        )
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CustomerFilterSheet(
    show: Boolean,
    state: CustomersUiState,
    onQuickFilterChange: (CustomerQuickFilter) -> Unit,
    onSortChange: (CustomerSort) -> Unit,
    onClusterFilterToggle: (String?) -> Unit,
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.customer_filter_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_customer_close),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.customer_filter_quick_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.quickFilter == CustomerQuickFilter.ALL,
                        onClick = { onQuickFilterChange(CustomerQuickFilter.ALL) },
                        label = { Text(stringResource(R.string.customer_filter_all_quick)) },
                    )
                    FilterChip(
                        selected = state.quickFilter == CustomerQuickFilter.HAS_PIN,
                        onClick = { onQuickFilterChange(CustomerQuickFilter.HAS_PIN) },
                        label = { Text(stringResource(R.string.customer_filter_has_pin)) },
                    )
                    FilterChip(
                        selected = state.quickFilter == CustomerQuickFilter.NO_PIN,
                        onClick = { onQuickFilterChange(CustomerQuickFilter.NO_PIN) },
                        label = { Text(stringResource(R.string.customer_filter_no_pin)) },
                    )
                    FilterChip(
                        selected = state.quickFilter == CustomerQuickFilter.VISITED,
                        onClick = { onQuickFilterChange(CustomerQuickFilter.VISITED) },
                        label = { Text(stringResource(R.string.customer_filter_visited)) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.customer_sort_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sorts = listOf(
                        CustomerSort.NEWEST to stringResource(R.string.customer_sort_newest),
                        CustomerSort.OLDEST to stringResource(R.string.customer_sort_oldest),
                        CustomerSort.RECENT_VISIT to stringResource(R.string.customer_sort_recent_visit),
                        CustomerSort.OLDEST_VISIT to stringResource(R.string.customer_sort_oldest_visit),
                        CustomerSort.MOST_VISITED to stringResource(R.string.customer_sort_most_visited),
                        CustomerSort.LEAST_VISITED to stringResource(R.string.customer_sort_least_visited),
                    )
                    sorts.forEach { (sort, label) ->
                        FilterChip(
                            selected = state.sort == sort,
                            onClick = { onSortChange(sort) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.customer_filter_cluster_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.selectedClusterId == null,
                        onClick = { onClusterFilterToggle(null) },
                        label = { Text(stringResource(R.string.customer_filter_all)) },
                    )
                    state.clusters.forEach { cluster ->
                        FilterChip(
                            selected = state.selectedClusterId == cluster.id,
                            onClick = { onClusterFilterToggle(cluster.id) },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.customer_cluster_chip,
                                        cluster.name,
                                        state.clusterCounts[cluster.id] ?: 0,
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.customer_filter_done))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CustomerCard(
    modifier: Modifier = Modifier,
    item: CustomerListItem,
    onClick: () -> Unit,
    onEditClick: () -> Unit = onClick,
) {
    val customer = item.customer
    val photoUrl = com.anfaro.courier.core.data.sync.housePhotoUrls(customer)
        .firstOrNull { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
    val pinned = hasPin(customer)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (pressed) scheme.surfaceContainer else scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        border = BorderStroke(
            1.dp,
            scheme.outlineVariant.copy(alpha = if (pressed) 0.85f else 0.6f),
        ),
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (photoUrl != null) {
                coil3.compose.AsyncImage(
                    model = photoUrl,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainer),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = customer.name.trim().firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp),
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = scheme.onPrimaryContainer,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(15.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (customer.address.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = customer.address,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val phone = customer.phoneNumber
                if (!phone.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = phone,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pinned || item.visited || item.clusterNames.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(9.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (pinned) {
                            CustomerTagChip(
                                text = stringResource(R.string.customer_badge_pinned),
                                container = scheme.primaryContainer.copy(alpha = 0.55f),
                                content = scheme.onPrimaryContainer,
                                icon = Icons.Outlined.Place,
                            )
                        }
                        if (item.visited) {
                            CustomerTagChip(
                                text = stringResource(R.string.customer_filter_visited),
                                container = scheme.tertiaryContainer,
                                content = scheme.onTertiaryContainer,
                                icon = Icons.Outlined.Check,
                            )
                        }
                        item.clusterNames.forEach { name ->
                            CustomerTagChip(
                                text = name,
                                container = scheme.surfaceVariant,
                                content = scheme.onSurfaceVariant,
                                icon = null,
                            )
                        }
                    }
                }
                val landmark = customer.landmark
                if (!landmark.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = landmark,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_customer_edit),
                        tint = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CustomerTagChip(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.height(24.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(11.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(11.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CustomerStatCard(
    count: Int,
    label: String,
    container: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    labelColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val grouped = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).format(count)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = grouped,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(-0.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerClusterChip(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(13.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                if (count != null) {
                    Text(
                        text = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).format(count),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(12.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        color = if (selected) {
                            scheme.onSecondaryContainer.copy(alpha = 0.7f)
                        } else {
                            scheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            labelColor = scheme.onSurface,
            selectedContainerColor = scheme.secondaryContainer,
            selectedLabelColor = scheme.onSecondaryContainer,
            selectedLeadingIconColor = scheme.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = scheme.outlineVariant,
            selectedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
            borderWidth = 1.dp,
            selectedBorderWidth = 0.dp,
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(start = if (selected) 10.dp else 14.dp, end = 14.dp),
        modifier = Modifier.heightIn(min = 36.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerEditorDialog(
    state: CustomerEditorState?,
    clusters: List<ClusterEntity>,
    visits: List<CustomerVisitEntity>,
    activeVisit: CustomerVisitEntity?,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onLandmarkChange: (String) -> Unit,
    onAccessInfoChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleCluster: (String) -> Unit,
    onCheckIn: (String, (Result<String>) -> Unit) -> Unit,
    onCheckOut: (String, (Result<Unit>) -> Unit) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
    onLatitudeChange: (String) -> Unit = {},
    onLongitudeChange: (String) -> Unit = {},
    onLocationCaptured: (Double, Double) -> Unit = { _, _ -> },
    onClearLocation: () -> Unit = {},
    onPickLocationOnMap: () -> Unit = {},
    onAddEditorPhoto: (ByteArray, String, String, (Result<String>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success("")) },
    onRemoveEditorPhoto: (String) -> Unit = {},
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
    )
    var shownState by remember { mutableStateOf(state) }
    SideEffect { if (state != null) shownState = state }
    val effectiveState = state ?: shownState

    CourierModalBottomSheet(
        show = state != null,
        onDismissRequest = onDismiss,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        val state = effectiveState ?: return@CourierModalBottomSheet
    var confirmDelete by remember(state.customerId) { mutableStateOf(false) }
    var showCheckInDialog by remember(state.customerId) { mutableStateOf(false) }
    var checkInNotes by remember(state.customerId) { mutableStateOf("") }
    var checkInBusy by remember(state.customerId) { mutableStateOf(false) }
    var checkOutBusy by remember(state.customerId) { mutableStateOf(false) }
    var visitMessage by remember(state.customerId) { mutableStateOf<String?>(null) }
    val visitRecordedText = stringResource(R.string.customer_visit_recorded)
    val checkedOutText = stringResource(R.string.customer_checked_out)
    val checkInFailedText = stringResource(R.string.customer_check_in_failed)
    val checkOutFailedText = stringResource(R.string.customer_check_out_failed)
    val visitOkText = stringResource(R.string.customer_ok)
    val editorContext = LocalContext.current
    val editorScope = rememberCoroutineScope()
    var locating by remember(state.customerId) { mutableStateOf(false) }
    var locationError by remember(state.customerId) { mutableStateOf<String?>(null) }
    var photoError by remember(state.customerId) { mutableStateOf<String?>(null) }
    val locationFailedText = stringResource(R.string.customer_location_failed)
    fun fetchMyLocation() {
        if (locating) return
        locating = true
        locationError = null
        editorScope.launch {
            try {
                CurrentLocationFetcher.fetch(editorContext).fold(
                    onSuccess = { (lat, lng) ->
                        locating = false
                        onLocationCaptured(lat, lng)
                    },
                    onFailure = {
                        locating = false
                        locationError = locationFailedText
                    },
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                locating = false
                throw e
            } catch (_: Exception) {
                locating = false
                locationError = locationFailedText
            }
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            CurrentLocationFetcher.hasLocationPermission(editorContext)
        if (granted) {
            fetchMyLocation()
        } else {
            locationError = locationFailedText
        }
    }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (state.isExisting) R.string.customer_edit_title else R.string.customer_new_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !state.isSaving) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_customer_close),
                        )
                    }
                }

                if (state.isLoading) {
                    SkeletonRows(count = 4, modifier = Modifier.fillMaxSize())
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_name)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.phoneNumber,
                            onValueChange = onPhoneChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_phone)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.address,
                            onValueChange = onAddressChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_address)) },
                            shape = MaterialTheme.shapes.medium,
                        )
                        Text(
                            text = stringResource(R.string.customer_location_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val hasCoords = state.latitude.isNotBlank() || state.longitude.isNotBlank()
                        Text(
                            text = if (hasCoords) {
                                "${state.latitude}, ${state.longitude}"
                            } else {
                                stringResource(R.string.customer_location_none)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.latitude,
                                onValueChange = onLatitudeChange,
                                modifier = Modifier.weight(1f),
                                label = { Text(stringResource(R.string.customer_latitude)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                                ),
                            )
                            OutlinedTextField(
                                value = state.longitude,
                                onValueChange = onLongitudeChange,
                                modifier = Modifier.weight(1f),
                                label = { Text(stringResource(R.string.customer_longitude)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (CurrentLocationFetcher.hasLocationPermission(editorContext)) {
                                        fetchMyLocation()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                            ),
                                        )
                                    }
                                },
                                enabled = !locating && !state.isSaving,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                            ) {
                                if (locating) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.customer_location_use_mine))
                            }
                            OutlinedButton(
                                onClick = {
                                    LocationPickStore.request(state.customerId)
                                    onPickLocationOnMap()
                                },
                                enabled = !state.isSaving,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.customer_location_pick_map))
                            }
                        }
                        if (hasCoords) {
                            TextButton(
                                onClick = onClearLocation,
                                enabled = !state.isSaving,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Text(stringResource(R.string.customer_location_clear))
                            }
                        }
                        locationError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        OutlinedTextField(
                            value = state.landmark,
                            onValueChange = onLandmarkChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_landmark)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.accessInfo,
                            onValueChange = onAccessInfoChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_access_info)) },
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = onNotesChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.customer_notes)) },
                            shape = MaterialTheme.shapes.medium,
                        )

                        Text(
                            text = stringResource(R.string.customer_clusters),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (clusters.isEmpty()) {
                            Text(
                                text = stringResource(R.string.customer_no_clusters),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                clusters.forEach { cluster ->
                                    FilterChip(
                                        selected = cluster.id in state.selectedClusterIds,
                                        onClick = { onToggleCluster(cluster.id) },
                                        label = { Text(cluster.name) },
                                    )
                                }
                            }
                        }

                        HousePhotoField(
                            photos = state.draftPhotos,
                            photosLabel = stringResource(R.string.customer_house_photos),
                            emptyText = stringResource(R.string.customer_photos_empty),
                            uploadingText = stringResource(R.string.customer_photo_uploading),
                            fromGalleryText = stringResource(R.string.customer_photo_from_gallery),
                            takePhotoText = stringResource(R.string.customer_photo_take_photo),
                            removeContentDescription = stringResource(R.string.cd_customer_remove_photo),
                            uploadFailedText = stringResource(R.string.customer_photo_upload_failed),
                            onAddPhoto = onAddEditorPhoto,
                            onRemovePhoto = onRemoveEditorPhoto,
                            onUploadError = { message -> photoError = message },
                            isUploading = state.isUploadingPhoto,
                            busy = state.isSaving,
                            imageModelFor = { entry -> StagedPhotos.fileForEntry(editorContext, entry) ?: entry },
                        )
                        photoError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        if (state.isExisting) {
                            Spacer(Modifier.height(4.dp))
                            VisitHistorySection(
                                visits = visits,
                                activeVisit = activeVisit,
                                checkOutBusy = checkOutBusy,
                                onCheckInClick = { showCheckInDialog = true },
                                onCheckOut = { visit ->
                                    checkOutBusy = true
                                    onCheckOut(visit.id) { result ->
                                        checkOutBusy = false
                                        result.onSuccess {
                                            visitMessage = checkedOutText
                                        }.onFailure { error ->
                                            visitMessage = error.message ?: checkOutFailedText
                                        }
                                    }
                                },
                            )
                        }

                        val error = state.error
                        if (!error.isNullOrBlank()) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.isExisting) {
                            TextButton(
                                onClick = { confirmDelete = true },
                                enabled = !state.isSaving,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.customer_delete))
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = onDismiss,
                                enabled = !state.isSaving,
                            ) {
                                Text(stringResource(R.string.customer_cancel))
                            }
                            Button(
                                onClick = onSave,
                                enabled = !state.isSaving,
                            ) {
                                if (state.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(stringResource(R.string.customer_save))
                                }
                            }
                        }
                    }
                }
            }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.customer_delete_title)) },
            text = { Text(stringResource(R.string.customer_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(state.customerId)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.customer_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.customer_cancel))
                }
            },
        )
    }

    if (showCheckInDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!checkInBusy) showCheckInDialog = false
            },
            title = { Text(stringResource(R.string.customer_check_in)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.customer_visit_notes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = checkInNotes,
                        onValueChange = { checkInNotes = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = {
                            Text(stringResource(R.string.customer_visit_notes_placeholder))
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !checkInBusy,
                    onClick = {
                        checkInBusy = true
                        onCheckIn(checkInNotes) { result ->
                            checkInBusy = false
                            result.onSuccess {
                                showCheckInDialog = false
                                checkInNotes = ""
                                visitMessage = visitRecordedText
                            }.onFailure { error ->
                                visitMessage = error.message ?: checkInFailedText
                            }
                        }
                    },
                ) {
                    if (checkInBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.customer_check_in))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !checkInBusy,
                    onClick = {
                        showCheckInDialog = false
                        checkInNotes = ""
                    },
                ) {
                    Text(stringResource(R.string.customer_cancel))
                }
            },
        )
    }

    visitMessage?.let { text ->
        AlertDialog(
            onDismissRequest = { visitMessage = null },
            title = { Text(text) },
            confirmButton = {
                TextButton(onClick = { visitMessage = null }) {
                    Text(visitOkText)
                }
            },
        )
    }
    }
}

@Composable
internal fun VisitHistorySection(
    visits: List<CustomerVisitEntity>,
    activeVisit: CustomerVisitEntity?,
    checkOutBusy: Boolean,
    onCheckInClick: () -> Unit,
    onCheckOut: (CustomerVisitEntity) -> Unit,
    showCheckIn: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.customer_visit_history),
                style = MaterialTheme.typography.titleMedium,
            )
            if (activeVisit == null && showCheckIn) {
                TextButton(onClick = onCheckInClick) {
                    Text(stringResource(R.string.customer_check_in))
                }
            }
        }

        if (activeVisit != null) {
            ActiveVisitCard(
                visit = activeVisit,
                checkOutBusy = checkOutBusy,
                onCheckOut = { onCheckOut(activeVisit) },
            )
        } else {
            visits.firstOrNull()?.let { lastVisit ->
                LastVisitCard(visit = lastVisit)
            }
        }

        if (visits.isEmpty()) {
            Text(
                text = stringResource(R.string.customer_no_visits),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visits.forEach { visit ->
                    key(visit.id) {
                        VisitHistoryRow(visit = visit)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveVisitCard(
    visit: CustomerVisitEntity,
    checkOutBusy: Boolean,
    onCheckOut: () -> Unit,
) {
    var now by remember(visit.id) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visit.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.customer_checked_in),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = formatVisitElapsed(now - visit.visitedAt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = formatVisitDate(visit.visitedAt),
                style = MaterialTheme.typography.bodySmall,
            )
            val notes = visit.notes
            if (!notes.isNullOrBlank()) {
                Text(
                    text = "“$notes”",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = onCheckOut,
                enabled = !checkOutBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (checkOutBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.customer_check_out))
                }
            }
        }
    }
}

@Composable
private fun LastVisitCard(visit: CustomerVisitEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${stringResource(R.string.customer_last_visited)}: ${formatVisitDate(visit.visitedAt)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            val checkedOutAt = visit.checkedOutAt
            if (checkedOutAt != null) {
                Text(
                    text = "${stringResource(R.string.customer_duration)}: ${formatVisitDuration(visit.visitedAt, checkedOutAt)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val userName = visit.userName
            if (!userName.isNullOrBlank()) {
                Text(
                    text = "${stringResource(R.string.customer_visited_by)} $userName",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val notes = visit.notes
            if (!notes.isNullOrBlank()) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun VisitHistoryRow(visit: CustomerVisitEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = visit.userName?.firstOrNull()?.uppercase() ?: "?",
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
                    text = formatVisitDate(visit.visitedAt),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val userName = visit.userName
                if (!userName.isNullOrBlank()) {
                    Text(
                        text = "${stringResource(R.string.customer_visited_by)} $userName",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val checkedOutAt = visit.checkedOutAt
                if (checkedOutAt != null) {
                    Text(
                        text = "${stringResource(R.string.customer_duration)}: ${formatVisitDuration(visit.visitedAt, checkedOutAt)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val notes = visit.notes
                if (!notes.isNullOrBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val VISIT_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatVisitDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(VISIT_TIME_FORMATTER)

private fun formatVisitElapsed(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun formatVisitDuration(visitedAt: Long, checkedOutAt: Long): String {
    val totalMin = ((checkedOutAt - visitedAt).coerceAtLeast(0L)) / 60_000L
    if (totalMin < 1L) return "<1m"
    val hours = totalMin / 60L
    val minutes = totalMin % 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}



@Composable
private fun QuickFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalCourierTokens.current
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = androidx.compose.foundation.shape.CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else tokens.cardBg,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.textSecondary,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder,
        ),
        shadowElevation = if (selected) 4.dp else 1.dp,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

private fun CustomerSort.labelRes(): Int = when (this) {
    CustomerSort.NEWEST -> R.string.customer_sort_newest
    CustomerSort.OLDEST -> R.string.customer_sort_oldest
    CustomerSort.RECENT_VISIT -> R.string.customer_sort_recent_visit
    CustomerSort.OLDEST_VISIT -> R.string.customer_sort_oldest_visit
    CustomerSort.MOST_VISITED -> R.string.customer_sort_most_visited
    CustomerSort.LEAST_VISITED -> R.string.customer_sort_least_visited
}
