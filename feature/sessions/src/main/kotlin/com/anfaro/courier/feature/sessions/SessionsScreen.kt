package com.anfaro.courier.feature.sessions

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import java.time.YearMonth
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.ripple
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.data.repository.PackageAssignment
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import com.anfaro.courier.core.designsystem.components.CourierDetailBarAction
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import com.anfaro.courier.core.designsystem.components.SkeletonRows
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.components.StatusBarSegment
import com.anfaro.courier.core.designsystem.components.StatusLegendRow
import com.anfaro.courier.core.designsystem.components.SessionDayChart
import com.anfaro.courier.core.designsystem.components.SessionDayPoint as ChartDayPoint
import com.anfaro.courier.core.designsystem.components.StatusStackedBar
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.Instant
import android.text.format.DateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private val DELIVERY_STATUSES = listOf(
    SessionRepository.STATUS_PENDING,
    SessionRepository.STATUS_DELIVERED,
    SessionRepository.STATUS_RETURNED,
    SessionRepository.STATUS_RESCHEDULED,
)

private sealed interface SessionsDestination {
    data object List : SessionsDestination
    data class Detail(val sessionId: String) : SessionsDestination
    data class Incoming(val sessionId: String, val incomingId: String) : SessionsDestination
    data class Timeline(val sessionId: String) : SessionsDestination
}

@Composable
fun SessionsRoute(
    onOpenMap: (List<String>) -> Unit = {},
    onOpenTimelineMap: (com.anfaro.courier.core.data.model.TimelineMapData) -> Unit = {},
    reopenTimeline: Boolean = false,
    onReopenTimelineConsumed: () -> Unit = {},
    onOpenCustomer: (String) -> Unit = {},
    onSessionDetailOpen: (Boolean) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    openSessionId: String? = null,
    onOpenSessionConsumed: () -> Unit = {},
    viewModel: SessionsViewModel = hiltViewModel(),
) {
    LaunchedEffect(openSessionId) {
        if (!openSessionId.isNullOrBlank()) {
            viewModel.openSession(openSessionId)
            onOpenSessionConsumed()
        }
    }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionId.collectAsStateWithLifecycle()
    val selectedIncomingId by viewModel.selectedIncomingId.collectAsStateWithLifecycle()
    val detail by viewModel.sessionDetail.collectAsStateWithLifecycle()
    val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()

    LaunchedEffect(selectedSessionId) {
        onSessionDetailOpen(selectedSessionId != null)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSessionDetailOpen(false) }
    }

    var showNewSessionDialog by rememberSaveable { mutableStateOf(false) }
    var showTimeline by remember { mutableStateOf(false) }
    LaunchedEffect(selectedSessionId) {
        if (selectedSessionId == null) showTimeline = false
    }
    // Returning from the full-screen Map History overlay (which
    // disposes this route) reopens the timeline for the still-selected
    // session instead of dropping back to the session detail.
    LaunchedEffect(reopenTimeline, selectedSessionId) {
        if (reopenTimeline && selectedSessionId != null) {
            showTimeline = true
            onReopenTimelineConsumed()
        }
    }

    // Predictive back (Android 14+): dragging back pulls the current
    // destination down with the finger; releasing past the threshold
    // completes the close with a fade handoff (see transitionSpec),
    // cancelling springs it back. The entry destination is captured at
    // gesture start so Incoming -> Session and Session -> List both work.
    val predictiveBack = remember { androidx.compose.animation.core.Animatable(0f) }
    var predictiveCompleted by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = selectedSessionId != null) { progress ->
        val fromIncoming = selectedIncomingId != null
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            when {
                showTimeline -> showTimeline = false
                fromIncoming -> viewModel.closeIncoming()
                else -> viewModel.closeSession()
            }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(180),
            )
            throw e
        }
    }
    // showTimeline is a reset key: closing the timeline changes neither
    // id, so without it predictiveBack would stay stuck at the gesture-end
    // transform (scaled/faded detail screen) after a timeline back.
    LaunchedEffect(selectedSessionId, selectedIncomingId, showTimeline) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(220),
            )
        }
    }

    var detailSnapshot by remember { mutableStateOf(detail) }
    LaunchedEffect(detail) {
        if (detail.session != null) detailSnapshot = detail
    }
    var incomingSnapshot by remember { mutableStateOf<Pair<IncomingSummary, List<DeliveryItem>>?>(null) }
    LaunchedEffect(detail, selectedIncomingId) {
        val incId = selectedIncomingId ?: return@LaunchedEffect
        val summary = detail.incomings.firstOrNull { it.incoming.id == incId } ?: return@LaunchedEffect
        incomingSnapshot = summary to detail.deliveriesByIncoming[summary.incoming.id].orEmpty()
    }

    val sessionsDestination = when {
        showTimeline && selectedSessionId != null ->
            SessionsDestination.Timeline(selectedSessionId!!)
        selectedIncomingId != null && selectedSessionId != null ->
            SessionsDestination.Incoming(selectedSessionId!!, selectedIncomingId!!)
        selectedSessionId != null -> SessionsDestination.Detail(selectedSessionId!!)
        else -> SessionsDestination.List
    }

    AnimatedContent(
        targetState = sessionsDestination,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Match the stock/shell predictive-back language: the
                // current screen scales down slightly (custom app bar
                // included in place) instead of sliding down.
                val prog = predictiveBack.value
                alpha = 1f - 0.15f * prog
                scaleX = 1f - 0.06f * prog
                scaleY = 1f - 0.06f * prog
            },
        transitionSpec = {
            val emphasized = CourierMotion.emphasized<IntOffset>()
            when {
                // Predictive-back completion: the outgoing screen was
                // already dragged down with the finger and the container
                // offset settles via LaunchedEffect, so just crossfade.
                predictiveCompleted ->
                    fadeIn(animationSpec = androidx.compose.animation.core.tween(200)) togetherWith
                        fadeOut(animationSpec = androidx.compose.animation.core.tween(200))

                targetState is SessionsDestination.Detail && initialState is SessionsDestination.List ->
                    (slideInVertically(emphasized) { it } +
                        fadeIn(animationSpec = androidx.compose.animation.core.tween(220))) togetherWith
                        fadeOut(animationSpec = androidx.compose.animation.core.tween(180))

                targetState is SessionsDestination.Incoming && initialState is SessionsDestination.Detail ->
                    (slideInVertically(emphasized) { it } +
                        fadeIn(animationSpec = androidx.compose.animation.core.tween(220))) togetherWith
                        fadeOut(animationSpec = androidx.compose.animation.core.tween(180))

                targetState is SessionsDestination.List && initialState is SessionsDestination.Detail ->
                    fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) togetherWith
                        (slideOutVertically(emphasized) { it } +
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(220)))

                targetState is SessionsDestination.Timeline && initialState is SessionsDestination.Detail ->
                    (slideInVertically(emphasized) { it } +
                        fadeIn(animationSpec = androidx.compose.animation.core.tween(220))) togetherWith
                        fadeOut(animationSpec = androidx.compose.animation.core.tween(180))

                targetState is SessionsDestination.Detail && initialState is SessionsDestination.Timeline ->
                    fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) togetherWith
                        (slideOutVertically(emphasized) { it } +
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(220)))

                targetState is SessionsDestination.Detail && initialState is SessionsDestination.Incoming ->
                    fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) togetherWith
                        (slideOutVertically(emphasized) { it } +
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(220)))

                else -> fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) togetherWith
                    fadeOut(animationSpec = androidx.compose.animation.core.tween(180))
            }
        },
        label = "sessions-route",
    ) { destination ->
    when (destination) {
        is SessionsDestination.List -> {
            val isSyncingSessions by viewModel.isSyncing.collectAsStateWithLifecycle()
            val periodOffset by viewModel.periodOffset.collectAsStateWithLifecycle()
            val allPeriods by viewModel.allPeriods.collectAsStateWithLifecycle()
            val selectedPeriodRange by viewModel.selectedPeriodRange.collectAsStateWithLifecycle()
            val earliestPeriodStart by viewModel.earliestPeriodStart.collectAsStateWithLifecycle()
            val dayChartData by viewModel.dayChartData.collectAsStateWithLifecycle()
            val statusBySession by viewModel.statusBySession.collectAsStateWithLifecycle()
            SessionsListScreen(
                sessions = sessions,
                dayPoints = dayChartData,
                statusBySession = statusBySession,
                onOpenSession = viewModel::openSession,
                onAddSession = { showNewSessionDialog = true },
                isRefreshing = isSyncingSessions,
                onRefresh = viewModel::refreshSync,
                periodOffset = periodOffset,
                allPeriods = allPeriods,
                selectedPeriodRange = selectedPeriodRange,
                earliestPeriodStart = earliestPeriodStart,
                onStepPeriod = viewModel::stepPeriod,
                onToggleAllPeriods = viewModel::toggleAllPeriods,
            )
            if (showNewSessionDialog) {
                SessionDateDialog(
                    title = stringResource(R.string.session_new_title),
                    initialDate = LocalDate.now().toString(),
                    confirmLabel = stringResource(R.string.session_create),
                    onDismiss = { showNewSessionDialog = false },
                    onConfirm = { date, onResult ->
                        viewModel.createSession(date) { result ->
                            onResult(result.map { Unit })
                            if (result.isSuccess) showNewSessionDialog = false
                        }
                    },
                )
            }
        }

        is SessionsDestination.Incoming -> {
            val incomingId = destination.incomingId
            val effectiveDetail = if (detail.session?.id == destination.sessionId) detail else detailSnapshot
            val summary = effectiveDetail.incomings.firstOrNull { it.incoming.id == incomingId }
                ?: incomingSnapshot?.takeIf { it.first.incoming.id == incomingId }?.first
            if (summary != null) {
                IncomingDetailScreen(
                    session = effectiveDetail.session,
                    summary = summary,
                    deliveries = effectiveDetail.deliveriesByIncoming[summary.incoming.id].orEmpty()
                        .ifEmpty {
                            incomingSnapshot
                                ?.takeIf { it.first.incoming.id == incomingId }
                                ?.second
                                .orEmpty()
                        },
                    customers = effectiveDetail.customers,
                    canEdit = effectiveDetail.session?.let { !it.finalized } ?: false,
                    onBack = viewModel::closeIncoming,
                    onEditTime = { millis, onResult ->
                        viewModel.updateIncomingTime(summary.incoming.id, millis, onResult)
                    },
                    onDelete = { onResult ->
                        viewModel.deleteIncoming(summary.incoming.id) { result ->
                            onResult(result)
                            if (result.isSuccess) viewModel.closeIncoming()
                        }
                    },
                    onAddDeliveries = { assignments, onResult ->
                        viewModel.addDeliveries(summary.incoming.id, assignments, onResult)
                    },
                    onUpdateDelivery = { deliveryId, status, packages, onResult ->
                        viewModel.updateDelivery(deliveryId, status, packages, onResult)
                    },
                    onSplitDelivery = { deliveryId, status, splitCount, onResult ->
                        viewModel.splitDelivery(deliveryId, status, splitCount, onResult)
                    },
                    onAssignPlaceholder = { deliveryId, customerId, count, status, onResult ->
                        viewModel.assignPlaceholder(deliveryId, customerId, count, status, onResult)
                    },
                    onCreateCustomer = { name, phone, address, onResult ->
                        viewModel.createQuickCustomer(name, phone, address, onResult)
                    },
                    onUpdatePlaceholderCount = { deliveryId, count, onResult ->
                        viewModel.updatePlaceholderCount(deliveryId, count, onResult)
                    },
                    onDeleteDelivery = { deliveryId, onResult ->
                        viewModel.deleteDelivery(deliveryId, onResult)
                    },
                    onOpenMap = onOpenMap,
                )
            } else if (effectiveDetail.session == null) {
                LoadingScreen()
            } else {
                LaunchedEffect(selectedIncomingId) { viewModel.closeIncoming() }
            }
        }

        is SessionsDestination.Timeline -> {
            val effectiveDetail = if (detail.session?.id == destination.sessionId) detail else detailSnapshot
            if (effectiveDetail.session == null) {
                LoadingScreen()
            } else {
                SessionTimelineScreen(
                    detail = effectiveDetail,
                    onBack = { showTimeline = false },
                    onOpenMap = onOpenTimelineMap,
                )
            }
        }

        is SessionsDestination.Detail -> {
            val effectiveDetail = if (detail.session?.id == destination.sessionId) detail else detailSnapshot
            val session = effectiveDetail.session
            if (session == null) {
                LoadingScreen()
            } else {
                SessionDetailScreen(
                    session = session,
                    incomings = effectiveDetail.incomings,
                    topCustomers = effectiveDetail.topCustomers,
                    onOpenCustomer = onOpenCustomer,
                    onOpenSearch = onOpenSearch,
                    customers = effectiveDetail.customers,
                    canEdit = !session.finalized,
                    isSuperAdmin = isSuperAdmin,
                    onBack = viewModel::closeSession,
                    onOpenIncoming = viewModel::openIncoming,
                    onEditDate = { date, onResult ->
                        viewModel.updateSessionDate(session.id, date, onResult)
                    },
                    onFinalize = { finalized, onResult ->
                        viewModel.setFinalized(session.id, finalized, onResult)
                    },
                    onDeleteSession = { onResult ->
                        viewModel.deleteSession(session.id) { result ->
                            onResult(result)
                            if (result.isSuccess) viewModel.closeSession()
                        }
                    },
                    onAddIncoming = { millis, assignments, placeholderCount, onResult ->
                        viewModel.addIncoming(session.id, millis, assignments, placeholderCount, onResult)
                    },
                    onOpenTimeline = { showTimeline = true },
                )
            }
        }
    }
    }
}

@Composable
private fun LoadingScreen() {
    SkeletonRows(count = 5, modifier = Modifier.fillMaxSize())
}

@Composable
private fun SessionPeriodSelector(
    periodOffset: Int,
    allPeriods: Boolean,
    selectedRange: Pair<java.time.LocalDate, java.time.LocalDate>?,
    earliestPeriodStart: java.time.LocalDate?,
    onStepPeriod: (Int) -> Unit,
    onToggleAllPeriods: () -> Unit,
) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val dateFormatter = java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy", locale)
    val canStepBack = !allPeriods && selectedRange != null &&
        earliestPeriodStart != null && selectedRange.first > earliestPeriodStart
    val canStepForward = !allPeriods && periodOffset < 0
    val label = when {
        allPeriods -> stringResource(R.string.session_filter_all)
        periodOffset == 0 -> stringResource(R.string.session_filter_current)
        selectedRange != null -> stringResource(
            R.string.session_filter_range,
            selectedRange.first.format(dateFormatter),
            selectedRange.second.format(dateFormatter),
        )
        else -> stringResource(R.string.session_filter_current)
    }
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onStepPeriod(-1) },
                enabled = canStepBack,
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardDoubleArrowLeft,
                    contentDescription = stringResource(R.string.session_period_previous),
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onToggleAllPeriods() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        (fadeIn(animationSpec = androidx.compose.animation.core.tween(180))) togetherWith
                            (fadeOut(animationSpec = androidx.compose.animation.core.tween(120)))
                    },
                    label = "session-period-label",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = { onStepPeriod(1) },
                enabled = canStepForward,
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardDoubleArrowRight,
                    contentDescription = stringResource(R.string.session_period_next),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionsListScreen(
    sessions: List<SessionEntity>,
    dayPoints: List<SessionDayData> = emptyList(),
    statusBySession: Map<String, SessionStatusCounts> = emptyMap(),
    onOpenSession: (String) -> Unit,
    onAddSession: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    periodOffset: Int = 0,
    allPeriods: Boolean = false,
    selectedPeriodRange: Pair<java.time.LocalDate, java.time.LocalDate>? = null,
    earliestPeriodStart: java.time.LocalDate? = null,
    onStepPeriod: (Int) -> Unit = {},
    onToggleAllPeriods: () -> Unit = {},
) {
    val pullRefreshState = rememberPullToRefreshState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val sessionsReveal = rememberPagedReveal(resetKey = listOf(periodOffset, allPeriods, selectedPeriodRange))
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(isRefreshing, pullRefreshState, onRefresh = onRefresh),
            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.session_list_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    )
                    SessionPeriodSelector(
                        periodOffset = periodOffset,
                        allPeriods = allPeriods,
                        selectedRange = selectedPeriodRange,
                        earliestPeriodStart = earliestPeriodStart,
                        onStepPeriod = onStepPeriod,
                        onToggleAllPeriods = onToggleAllPeriods,
                    )
                }
            }
            if (dayPoints.isNotEmpty()) {
                item {
                    SessionDayChart(
                        points = dayPoints.map { day ->
                            ChartDayPoint(
                                label = day.date.dayOfMonth.toString(),
                                total = day.total,
                                delivered = day.delivered,
                            )
                        },
                        deliveredLabel = stringResource(R.string.delivery_status_delivered),
                        totalLabel = stringResource(R.string.session_chart_total),
                    )
                }
            }
            if (sessions.isEmpty()) {
                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyState(
                            title = stringResource(R.string.session_empty_title),
                            body = stringResource(R.string.session_empty_body),
                        )
                    }
                }
            } else {
                itemsIndexed(sessions.take(sessionsReveal.visibleCount), key = { _, session -> session.id }) { index, session ->
                    SessionCard(
                        modifier = Modifier.animateItem().staggeredEnter(index),
                        session = session,
                        counts = statusBySession[session.id],
                        onClick = { onOpenSession(session.id) },
                    )
                }
                if (sessionsReveal.visibleCount < sessions.size) {
                    item {
                        PagedLoadMoreFooter(hasMore = true, onLoadMore = sessionsReveal::loadMore)
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddSession,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
                    .size(64.dp),
                shape = RoundedCornerShape(20.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.cd_session_add),
            )
        }
    }
}

@Composable
private fun SessionStatusCounts.barSegments(): List<StatusBarSegment> {
    val scheme = MaterialTheme.colorScheme
    return listOf(
        StatusBarSegment(color = scheme.tertiary, fraction = fraction(delivered)),
        StatusBarSegment(color = scheme.error, fraction = fraction(returned)),
        StatusBarSegment(color = scheme.secondary, fraction = fraction(rescheduled)),
        StatusBarSegment(color = scheme.surfaceVariant, fraction = fraction(pending)),
    )
}

@Composable
private fun SessionCard(
    modifier: Modifier = Modifier,
    session: SessionEntity,
    counts: SessionStatusCounts? = null,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val storedTotal = session.totalPackages.toIntOrNull() ?: 0
    val storedDelivered = session.deliveredPackages.toIntOrNull() ?: 0
    // Live delivery-derived counts win over the stored counter, which can
    // drift when deliveries change without a following recalc.
    val effectiveCounts = counts?.takeIf { it.total > 0 }
        ?: SessionStatusCounts(
            delivered = storedDelivered,
            pending = (storedTotal - storedDelivered).coerceAtLeast(0),
        )
    val total = effectiveCounts.total
    val delivered = effectiveCounts.delivered
    val progress = if (total > 0) {
        (delivered.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percent = (progress * 100).roundToInt()

    CourierCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        text = formatSessionDate(session.date, locale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pluralStringResource(R.plurals.session_summary, total, total, delivered),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (session.finalized) {
                    StatusPill(text = stringResource(R.string.session_finalized_badge))
                }
            }
            StatusStackedBar(
                segments = effectiveCounts.barSegments(),
                height = 10.dp,
            )
        }
    }
}

@Composable
private fun TopCustomerRankRow(
    rank: SessionCustomerRank,
    index: Int,
    onOpenCustomer: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val (medalBg, medalFg) = when (index) {
        0 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        1 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        2 -> scheme.surfaceContainerHighest to scheme.onSurface
        else -> androidx.compose.ui.graphics.Color.Transparent to scheme.onSurfaceVariant
    }
    val fraction = if (rank.total > 0) rank.delivered.toFloat() / rank.total else 0f
    val a11yLabel = stringResource(
        R.string.session_top_customer_a11y,
        index + 1,
        rank.customerName,
        rank.delivered,
        rank.total,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = a11yLabel }
            .clickable { onOpenCustomer(rank.customerId) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(medalBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.ExtraBold,
                color = medalFg,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = rank.customerName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(scheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(scheme.tertiary),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${rank.delivered}/${rank.total}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.delivery_status_delivered),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SessionDetailScreen(
    session: SessionEntity,
    incomings: List<IncomingSummary>,
    topCustomers: List<SessionCustomerRank> = emptyList(),
    onOpenCustomer: (String) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    customers: List<CustomerEntity>,
    canEdit: Boolean,
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onOpenIncoming: (String) -> Unit,
    onEditDate: (String, (Result<Unit>) -> Unit) -> Unit,
    onFinalize: (Boolean, (Result<Unit>) -> Unit) -> Unit,
    onDeleteSession: ((Result<Unit>) -> Unit) -> Unit,
    onAddIncoming: (Long, List<PackageAssignment>, Int, (Result<String>) -> Unit) -> Unit,
    onOpenTimeline: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    var showEditDate by remember { mutableStateOf(false) }
    var showFinalizeConfirm by remember { mutableStateOf(false) }
    var showUnfinalizeConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddIncoming by remember { mutableStateOf(false) }
    var actionInProgress by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val genericError = stringResource(R.string.session_error_generic)

    val total = incomings.sumOf { it.totalPackages }
    val delivered = incomings.sumOf { it.deliveredPackages }
    val returned = incomings.sumOf { it.returnedPackages }
    val rescheduled = incomings.sumOf { it.rescheduledPackages }
    val pending = incomings.sumOf { it.pendingPackages }
    val progress = if (total > 0) {
        (delivered.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percent = (progress * 100).roundToInt()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            CourierDetailAppBar(
                title = formatSessionDate(session.date, locale),
                subtitle = stringResource(R.string.session_deliveries_subtitle, total),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_session_back),
            ) {
                if (canEdit) {
                    IconButton(
                        onClick = { showEditDate = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_session_edit_date),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                CourierDetailBarAction(
                    onClick = onOpenSearch,
                    icon = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_session_search),
                )
                Spacer(Modifier.width(8.dp))
                if (!session.finalized) {
                    Button(
                        onClick = { showFinalizeConfirm = true },
                        enabled = !actionInProgress,
                        modifier = Modifier.height(36.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            stringResource(R.string.session_finalize),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else if (isSuperAdmin) {
                    Button(
                        onClick = { showUnfinalizeConfirm = true },
                        enabled = !actionInProgress,
                        modifier = Modifier.height(36.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            stringResource(R.string.session_unfinalize),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CourierSpacing.xl),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        percent >= 80 -> MaterialTheme.colorScheme.tertiary
                                        percent >= 50 -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.error
                                    },
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = pluralStringResource(R.plurals.session_summary, total, total, delivered),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.incoming_delivery_count,
                                            incomings.sumOf { it.deliveryCount },
                                            incomings.sumOf { it.deliveryCount },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (total > 0) {
                                val scheme = MaterialTheme.colorScheme
                                StatusStackedBar(
                                    segments = SessionStatusCounts(
                                        delivered = delivered,
                                        returned = returned,
                                        rescheduled = rescheduled,
                                        pending = pending,
                                    ).barSegments(),
                                    height = 14.dp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (delivered > 0) {
                                        StatusLegendRow(
                                            color = scheme.tertiary,
                                            label = stringResource(R.string.delivery_status_delivered),
                                            count = delivered,
                                            percent = (progress * 100).roundToInt(),
                                        )
                                    }
                                    if (returned > 0) {
                                        StatusLegendRow(
                                            color = scheme.error,
                                            label = stringResource(R.string.delivery_status_returned),
                                            count = returned,
                                            percent = if (total > 0) (returned * 100f / total).roundToInt() else 0,
                                        )
                                    }
                                    if (rescheduled > 0) {
                                        StatusLegendRow(
                                            color = scheme.secondary,
                                            label = stringResource(R.string.delivery_status_rescheduled),
                                            count = rescheduled,
                                            percent = if (total > 0) (rescheduled * 100f / total).roundToInt() else 0,
                                        )
                                    }
                                    if (pending > 0) {
                                        StatusLegendRow(
                                            color = scheme.surfaceVariant,
                                            label = stringResource(R.string.delivery_status_pending),
                                            count = pending,
                                            percent = if (total > 0) (pending * 100f / total).roundToInt() else 0,
                                        )
                                    }
                                }
                            }
                            if (session.finalized) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = onOpenTimeline,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Timeline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.timeline_open))
                                }
                            }
                            if (!session.finalized || isSuperAdmin) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    TextButton(
                                        onClick = { showDeleteConfirm = true },
                                        enabled = !actionInProgress,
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
                                        Text(stringResource(R.string.session_delete))
                                    }
                                }
                            }
                        }
                    }
                }

                if (topCustomers.isNotEmpty()) {
                    item {
                        val ranked = topCustomers.take(10)
                        var topExpanded by remember(session.id) { mutableStateOf(false) }
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (topExpanded) 180f else 0f,
                            animationSpec = tween(220),
                            label = "top-customers-chevron",
                        )
                        val topToggleLabel = stringResource(
                            if (topExpanded) R.string.session_top_customers_collapse
                            else R.string.session_top_customers_expand,
                        )
                        CourierCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(CourierSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { stateDescription = topToggleLabel }
                                        .clickable { topExpanded = !topExpanded },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.session_top_customers).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = pluralStringResource(R.plurals.session_customers_count, ranked.size, ranked.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = topToggleLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                            .graphicsLayer { rotationZ = chevronRotation },
                                    )
                                }
                                TopCustomerRankRow(
                                    rank = ranked.first(),
                                    index = 0,
                                    onOpenCustomer = onOpenCustomer,
                                )
                                AnimatedVisibility(
                                    visible = topExpanded,
                                    enter = expandVertically(animationSpec = tween(240)) +
                                        fadeIn(animationSpec = tween(220)),
                                    exit = shrinkVertically(animationSpec = tween(200)) +
                                        fadeOut(animationSpec = tween(160)),
                                ) {
                                    Column {
                                        ranked.drop(1).forEachIndexed { dropIndex, rank ->
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.padding(start = 38.dp),
                                            )
                                            TopCustomerRankRow(
                                                rank = rank,
                                                index = dropIndex + 1,
                                                onOpenCustomer = onOpenCustomer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = stringResource(R.string.session_incomings_title))
                }

                if (incomings.isEmpty()) {
                    item {
                        CourierCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyState(
                                title = stringResource(R.string.incoming_empty_title),
                                body = stringResource(R.string.incoming_empty_body),
                            )
                        }
                    }
                } else {
                    items(incomings, key = { it.incoming.id }) { summary ->
                        IncomingCard(
                            summary = summary,
                            onClick = { onOpenIncoming(summary.incoming.id) },
                        )
                    }
                }
            }
        }

        if (canEdit) {
            FloatingActionButton(
                onClick = { showAddIncoming = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .size(64.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_session_add_incoming),
                )
            }
        }
    }

    if (showEditDate) {
        SessionDateDialog(
            title = stringResource(R.string.session_edit_date_title),
            initialDate = session.date,
            confirmLabel = stringResource(R.string.session_save),
            onDismiss = { showEditDate = false },
            onConfirm = { date, onResult ->
                onEditDate(date) { result ->
                    onResult(result)
                    if (result.isSuccess) showEditDate = false
                }
            },
        )
    }

    AddIncomingDialog(
            show = showAddIncoming,
            sessionDate = session.date,
            customers = customers,
            onDismiss = { showAddIncoming = false },
            onConfirm = { millis, assignments, placeholderCount, onResult ->
                onAddIncoming(millis, assignments, placeholderCount) { result ->
                    onResult(result)
                    if (result.isSuccess) showAddIncoming = false
                }
            },
        )

    if (showFinalizeConfirm) {
        AlertDialog(
            onDismissRequest = { showFinalizeConfirm = false },
            title = { Text(stringResource(R.string.session_finalize_title)) },
            text = { Text(stringResource(R.string.session_finalize_body)) },
            confirmButton = {
                TextButton(
                    enabled = !actionInProgress,
                    onClick = {
                        showFinalizeConfirm = false
                        actionInProgress = true
                        onFinalize(true) { result ->
                            actionInProgress = false
                            result.onFailure { message = it.message ?: genericError }
                        }
                    },
                ) {
                    Text(stringResource(R.string.session_finalize))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalizeConfirm = false }) {
                    Text(stringResource(R.string.session_cancel))
                }
            },
        )
    }

    if (showUnfinalizeConfirm) {
        AlertDialog(
            onDismissRequest = { showUnfinalizeConfirm = false },
            title = { Text(stringResource(R.string.session_unfinalize_title)) },
            text = { Text(stringResource(R.string.session_unfinalize_body)) },
            confirmButton = {
                TextButton(
                    enabled = !actionInProgress,
                    onClick = {
                        showUnfinalizeConfirm = false
                        actionInProgress = true
                        onFinalize(false) { result ->
                            actionInProgress = false
                            result.onFailure { message = it.message ?: genericError }
                        }
                    },
                ) {
                    Text(stringResource(R.string.session_unfinalize))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnfinalizeConfirm = false }) {
                    Text(stringResource(R.string.session_cancel))
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.session_delete_title)) },
            text = { Text(stringResource(R.string.session_delete_body)) },
            confirmButton = {
                TextButton(
                    enabled = !actionInProgress,
                    onClick = {
                        showDeleteConfirm = false
                        actionInProgress = true
                        onDeleteSession { result ->
                            actionInProgress = false
                            result.onFailure { message = it.message ?: genericError }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.session_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.session_cancel))
                }
            },
        )
    }


    val notifySession = rememberCourierNotifier()
    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            notifySession(text)
            message = null
        }
    }
}

@Composable
private fun IncomingCard(
    summary: IncomingSummary,
    onClick: () -> Unit,
) {
    CourierCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        text = formatTime(summary.incoming.time),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.incoming_summary,
                            summary.totalPackages,
                            summary.deliveredPackages,
                            summary.totalPackages,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.incoming_delivery_count, summary.deliveryCount, summary.deliveryCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusStackedBar(
                segments = SessionStatusCounts(
                    delivered = summary.deliveredPackages,
                    returned = summary.returnedPackages,
                    rescheduled = summary.rescheduledPackages,
                    pending = summary.pendingPackages,
                ).barSegments(),
                height = 10.dp,
            )
        }
    }
}

@Composable
private fun IncomingDetailScreen(
    session: SessionEntity?,
    summary: IncomingSummary,
    deliveries: List<DeliveryItem>,
    customers: List<CustomerEntity>,
    canEdit: Boolean,
    onBack: () -> Unit,
    onEditTime: (Long, (Result<Unit>) -> Unit) -> Unit,
    onDelete: ((Result<Unit>) -> Unit) -> Unit,
    onAddDeliveries: (List<PackageAssignment>, (Result<List<String>>) -> Unit) -> Unit,
    onUpdateDelivery: (String, String, Int, (Result<Unit>) -> Unit) -> Unit,
    onUpdatePlaceholderCount: (String, Int, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onSplitDelivery: (String, String, Int, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) },
    onAssignPlaceholder: (String, String, Int, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.success(Unit)) },
    onCreateCustomer: (String, String, String, (Result<String>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success("")) },
    onDeleteDelivery: (String, (Result<Unit>) -> Unit) -> Unit,
    onOpenMap: (List<String>) -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    var showEditTime by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddDeliveries by remember { mutableStateOf(false) }
    var editingDelivery by remember { mutableStateOf<DeliveryItem?>(null) }
    var splitRequest by remember { mutableStateOf<SplitRequest?>(null) }
    var assignTargetStatus by remember { mutableStateOf<String?>(null) }
    var showPlaceholderEdit by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var actionInProgress by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val genericError = stringResource(R.string.session_error_generic)

    val progress = if (summary.totalPackages > 0) {
        (summary.deliveredPackages.toFloat() / summary.totalPackages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val placeholderItem = deliveries.firstOrNull {
        PlaceholderCustomer.isPlaceholder(it.delivery.customerId)
    }
    val realDeliveries = deliveries.filterNot {
        PlaceholderCustomer.isPlaceholder(it.delivery.customerId)
    }
    fun packagesOfStatus(status: String): Int = realDeliveries
        .filter { it.delivery.status == status }
        .sumOf { it.delivery.packages.toIntOrNull() ?: 0 }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CourierDetailAppBar(
                title = formatTime(summary.incoming.time),
                subtitle = session?.let { formatSessionDate(it.date, locale) },
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_session_back),
            ) {
                if (canEdit) {
                    IconButton(onClick = { showEditTime = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_session_edit_incoming),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_session_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CourierSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.incoming_summary,
                                    summary.totalPackages,
                                    summary.deliveredPackages,
                                    summary.totalPackages,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            StatusStackedBar(
                                segments = SessionStatusCounts(
                                    delivered = summary.deliveredPackages,
                                    returned = summary.returnedPackages,
                                    rescheduled = summary.rescheduledPackages,
                                    pending = summary.pendingPackages,
                                ).barSegments(),
                                height = 10.dp,
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.incoming_delivery_count,
                                    summary.deliveryCount,
                                    summary.deliveryCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                listOf(
                                    SessionRepository.STATUS_DELIVERED,
                                    SessionRepository.STATUS_RETURNED,
                                    SessionRepository.STATUS_RESCHEDULED,
                                    SessionRepository.STATUS_PENDING,
                                ).forEach { status ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = packagesOfStatus(status).toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = deliveryStatusText(status),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (placeholderItem != null) {
                    item {
                        PlaceholderCard(
                            packages = placeholderItem.delivery.packages.toIntOrNull() ?: 0,
                            canEdit = canEdit,
                            onAssign = { status -> assignTargetStatus = status },
                            onEdit = { showPlaceholderEdit = true },
                        )
                    }
                }

                item {
                    SectionHeader(title = stringResource(R.string.session_deliveries_title))
                }

                val pendingCustomerIds = deliveries
                    .filter { it.delivery.status == SessionRepository.STATUS_PENDING }
                    .filterNot { PlaceholderCustomer.isPlaceholder(it.delivery.customerId) }
                    .map { it.delivery.customerId }
                    .distinct()
                if (pendingCustomerIds.isNotEmpty()) {
                    item {
                        Button(
                            onClick = { onOpenMap(pendingCustomerIds) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.incoming_view_pending_map, pendingCustomerIds.size))
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val filterOptions = listOf<Pair<String?, Int>>(
                            null to realDeliveries.sumOf { it.delivery.packages.toIntOrNull() ?: 0 },
                            SessionRepository.STATUS_PENDING to packagesOfStatus(SessionRepository.STATUS_PENDING),
                            SessionRepository.STATUS_DELIVERED to packagesOfStatus(SessionRepository.STATUS_DELIVERED),
                            SessionRepository.STATUS_RETURNED to packagesOfStatus(SessionRepository.STATUS_RETURNED),
                            SessionRepository.STATUS_RESCHEDULED to packagesOfStatus(SessionRepository.STATUS_RESCHEDULED),
                        )
                        filterOptions.forEach { (status, count) ->
                            val label = if (status == null) {
                                stringResource(R.string.incoming_filter_all)
                            } else {
                                deliveryStatusText(status)
                            }
                            FilterChip(
                                selected = statusFilter == status,
                                onClick = { statusFilter = status },
                                label = { Text("$label · $count") },
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(32.dp)
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color.Transparent,
                                        MaterialTheme.colorScheme.background,
                                    ),
                                ),
                            ),
                    )
                    }
                }

                if (realDeliveries.isEmpty()) {
                    item {
                        CourierCard(modifier = Modifier.fillMaxWidth()) {
                            EmptyState(
                                title = stringResource(R.string.delivery_empty_title),
                                body = stringResource(R.string.delivery_empty_body),
                            )
                        }
                    }
                } else {
                    val visibleDeliveries = realDeliveries
                        .filter { statusFilter == null || it.delivery.status == statusFilter }
                    val groupedDeliveries = groupDeliveriesForStack(visibleDeliveries)
                    if (groupedDeliveries.isEmpty()) {
                        item {
                            CourierCard(modifier = Modifier.fillMaxWidth()) {
                                EmptyState(
                                    title = stringResource(R.string.incoming_no_status_matches),
                                    body = "",
                                )
                            }
                        }
                    } else {
                        for (group in groupedDeliveries) {
                            item(key = "group-" + group.first().delivery.customerId) {
                                Box(modifier = Modifier.fillMaxWidth().animateItem()) {
                                    CustomerDeliveryGroupCard(
                                        group = group,
                                        canEdit = canEdit,
                                        onEdit = { item ->
                                            if (canEdit && !SessionRepository.isTerminalStatus(item.delivery.status)) {
                                                editingDelivery = item
                                            }
                                        },
                                        onQuickStatus = { item, status ->
                                            val pkgs = item.delivery.packages.toIntOrNull() ?: 1
                                            if (pkgs > 1 && status != item.delivery.status) {
                                                splitRequest = SplitRequest(
                                                    deliveryId = item.delivery.id,
                                                    customerName = item.customerName,
                                                    currentPackages = pkgs,
                                                    currentStatus = item.delivery.status,
                                                    targetStatus = status,
                                                )
                                            } else {
                                                onUpdateDelivery(item.delivery.id, status, pkgs) { result ->
                                                    result.onFailure { error ->
                                                        message = error.message ?: genericError
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (canEdit) {
            FloatingActionButton(
                onClick = { showAddDeliveries = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .size(64.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_session_add_deliveries),
                )
            }
        }
    }

    if (showEditTime) {
        TimeEditDialog(
            title = stringResource(R.string.incoming_time_title),
            initialTime = formatTime(summary.incoming.time),
            onDismiss = { showEditTime = false },
            onConfirm = { timeText, onResult ->
                val sessionDate = session?.date
                val millis = sessionDate?.let { parseSessionDateTime(it, timeText) }
                if (millis == null) {
                    onResult(Result.failure(IllegalArgumentException("Invalid time")))
                } else {
                    onEditTime(millis) { result ->
                        onResult(result)
                        if (result.isSuccess) showEditTime = false
                    }
                }
            },
        )
    }

    AddDeliveriesDialog(
            show = showAddDeliveries,
            customers = customers,
            onDismiss = { showAddDeliveries = false },
            onConfirm = { assignments, onResult ->
                onAddDeliveries(assignments) { result ->
                    onResult(result)
                    if (result.isSuccess) showAddDeliveries = false
                }
            },
        )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.incoming_delete_title)) },
            text = { Text(stringResource(R.string.incoming_delete_body)) },
            confirmButton = {
                TextButton(
                    enabled = !actionInProgress,
                    onClick = {
                        showDeleteConfirm = false
                        actionInProgress = true
                        onDelete { result ->
                            actionInProgress = false
                            result.onFailure { message = it.message ?: genericError }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.session_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.session_cancel))
                }
            },
        )
    }

    DeliveryEditDialog(
            item = editingDelivery,
            onDismiss = { editingDelivery = null },
            onSave = { status, packages, onResult ->
                val target = editingDelivery
                if (target == null) {
                    onResult(Result.failure(IllegalStateException("No delivery selected")))
                } else {
                    onUpdateDelivery(target.delivery.id, status, packages) { result ->
                        onResult(result)
                        if (result.isSuccess) editingDelivery = null
                    }
                }
            },
            onDelete = { onResult ->
                val target = editingDelivery
                if (target == null) {
                    onResult(Result.failure(IllegalStateException("No delivery selected")))
                } else {
                    onDeleteDelivery(target.delivery.id) { result ->
                        onResult(result)
                        if (result.isSuccess) editingDelivery = null
                    }
                }
            },
            onSplitStatusChange = { targetStatus ->
                editingDelivery?.let { item ->
                    editingDelivery = null
                    splitRequest = SplitRequest(
                        deliveryId = item.delivery.id,
                        customerName = item.customerName,
                        currentPackages = item.delivery.packages.toIntOrNull() ?: 1,
                        currentStatus = item.delivery.status,
                        targetStatus = targetStatus,
                    )
                }
            },
        )

    SplitDeliveryDialog(
            request = splitRequest,
            onDismiss = { splitRequest = null },
            onConfirm = { splitCount, onResult ->
                val target = splitRequest
                if (target == null) {
                    onResult(Result.failure(IllegalStateException("No split selected")))
                } else {
                    onSplitDelivery(target.deliveryId, target.targetStatus, splitCount) { result ->
                        onResult(result)
                        result.onFailure { error ->
                            message = error.message ?: genericError
                        }
                        if (result.isSuccess) splitRequest = null
                    }
                }
            },
        )

    AssignPlaceholderDialog(
                placeholderItem = placeholderItem,
                targetStatus = assignTargetStatus,
                customers = customers,
                onDismiss = { assignTargetStatus = null },
                onConfirm = { customerId, count, status, onResult ->
                    val placeholder = placeholderItem
                    if (placeholder == null) {
                        onResult(Result.failure(IllegalStateException("No placeholder selected")))
                    } else {
                        onAssignPlaceholder(placeholder.delivery.id, customerId, count, status) { result ->
                            onResult(result)
                            if (result.isSuccess) assignTargetStatus = null
                        }
                    }
                },
                onCreateCustomer = onCreateCustomer,
            )

    PlaceholderEditDialog(
                show = showPlaceholderEdit,
                currentCount = placeholderItem?.delivery?.packages?.toIntOrNull(),
                onDismiss = { showPlaceholderEdit = false },
                onSave = { count, onResult ->
                    val placeholder = placeholderItem
                    if (placeholder == null) {
                        onResult(Result.failure(IllegalStateException("No placeholder selected")))
                    } else {
                        onUpdatePlaceholderCount(placeholder.delivery.id, count) { result ->
                            onResult(result)
                            if (result.isSuccess) showPlaceholderEdit = false
                        }
                    }
                },
                onDelete = { onResult ->
                    val placeholder = placeholderItem
                    if (placeholder == null) {
                        onResult(Result.failure(IllegalStateException("No placeholder selected")))
                    } else {
                        onUpdatePlaceholderCount(placeholder.delivery.id, 0) { result ->
                            onResult(result)
                            if (result.isSuccess) showPlaceholderEdit = false
                        }
                    }
                },
            )

    val notifySession = rememberCourierNotifier()
    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            notifySession(text)
            message = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderEditDialog(
    show: Boolean,
    currentCount: Int?,
    onDismiss: () -> Unit,
    onSave: (Int, (Result<Unit>) -> Unit) -> Unit,
    onDelete: ((Result<Unit>) -> Unit) -> Unit,
) {
    var shownCount by remember { mutableStateOf(currentCount) }
    SideEffect { if (currentCount != null) shownCount = currentCount }
    val effectiveCount = currentCount ?: shownCount
    var busy by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        val currentCount = effectiveCount ?: return@CourierModalBottomSheet
        // Anchored once per opening: sync updates landing underneath while
        // the sheet is open must not snap the in-progress edit back.
        var count by remember { mutableIntStateOf(currentCount) }
        var error by remember { mutableStateOf<String?>(null) }
        var confirmDelete by remember { mutableStateOf(false) }
        val genericError = stringResource(R.string.session_error_generic)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(CourierSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.incoming_placeholder_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.incoming_placeholder_remaining, currentCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    PackageStepper(
                        packages = count,
                        min = 0,
                        enabled = !busy,
                        onChange = {
                            count = it
                            error = null
                            confirmDelete = false
                        },
                    )
                }
                val currentError = error
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = {
                        if (busy) return@Button
                        if (!confirmDelete) {
                            confirmDelete = true
                            return@Button
                        }
                        busy = true
                        error = null
                        onDelete { result ->
                            busy = false
                            result.onFailure { error = it.message ?: genericError }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(
                                if (confirmDelete) {
                                    R.string.incoming_placeholder_delete_confirm
                                } else {
                                    R.string.incoming_placeholder_delete
                                },
                            ),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(R.string.session_cancel))
                }
                Button(
                onClick = {
                    if (busy) return@Button
                    busy = true
                    error = null
                    onSave(count) { result ->
                        busy = false
                        result.onFailure { error = it.message ?: genericError }
                    }
                },
                enabled = !busy,
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.session_save))
                }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderCard(
    packages: Int,
    canEdit: Boolean,
    onAssign: (String) -> Unit,
    onEdit: () -> Unit = {},
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.incoming_placeholder_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.incoming_placeholder_remaining, packages),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_session_edit_placeholder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (canEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAssign(SessionRepository.STATUS_DELIVERED) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Text(deliveryStatusText(SessionRepository.STATUS_DELIVERED))
                    }
                    OutlinedButton(
                        onClick = { onAssign(SessionRepository.STATUS_RETURNED) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Text(deliveryStatusText(SessionRepository.STATUS_RETURNED))
                    }
                    OutlinedButton(
                        onClick = { onAssign(SessionRepository.STATUS_RESCHEDULED) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Text(deliveryStatusText(SessionRepository.STATUS_RESCHEDULED))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerDeliveryGroupCard(
    group: List<DeliveryItem>,
    canEdit: Boolean,
    onEdit: (DeliveryItem) -> Unit,
    onQuickStatus: (DeliveryItem, String) -> Unit,
) {
    val first = group.first()
    val totalPackages = group.sumOf { it.delivery.packages.toIntOrNull() ?: 0 }
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = first.customerName.trim().firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = first.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (first.customerAddress.isNotBlank()) {
                        Text(
                            text = first.customerAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                StatusPill(text = pluralStringResource(R.plurals.session_delivery_packages, totalPackages, totalPackages))
            }
            group.forEach { item ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                DeliveryGroupRow(
                    item = item,
                    canEdit = canEdit,
                    onEdit = onEdit,
                    onQuickStatus = onQuickStatus,
                )
            }
        }
    }
}

@Composable
private fun DeliveryGroupRow(
    item: DeliveryItem,
    canEdit: Boolean,
    onEdit: (DeliveryItem) -> Unit,
    onQuickStatus: (DeliveryItem, String) -> Unit,
) {
    val packages = item.delivery.packages.toIntOrNull() ?: 0
    val terminal = SessionRepository.isTerminalStatus(item.delivery.status)
    val editable = canEdit && !terminal
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = editable) { onEdit(item) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DeliveryStatusPill(item.delivery.status)
            Text(
                text = pluralStringResource(R.plurals.session_delivery_packages, packages, packages),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (terminal && canEdit) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.cd_delivery_locked),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (editable) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.cd_session_edit_delivery),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (editable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DELIVERY_STATUSES.forEach { status ->
                    val selected = item.delivery.status == status
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = !selected) { onQuickStatus(item, status) },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            },
                        ),
                    ) {
                        Text(
                            text = stringResource(deliveryStatusTextRes(status)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (terminal && canEdit) {
            Text(
                text = stringResource(R.string.delivery_final_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun deliveryStatusTextRes(status: String): Int = when (status) {
    SessionRepository.STATUS_DELIVERED -> R.string.delivery_status_delivered
    SessionRepository.STATUS_RETURNED -> R.string.delivery_status_returned
    SessionRepository.STATUS_RESCHEDULED -> R.string.delivery_status_rescheduled
    else -> R.string.delivery_status_pending
}

@Composable
internal fun DeliveryStatusPill(status: String) {
    when (status) {
        SessionRepository.STATUS_DELIVERED -> StatusPill(
            text = stringResource(R.string.delivery_status_delivered),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        SessionRepository.STATUS_RETURNED -> StatusPill(
            text = stringResource(R.string.delivery_status_returned),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
        SessionRepository.STATUS_RESCHEDULED -> StatusPill(
            text = stringResource(R.string.delivery_status_rescheduled),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        else -> StatusPill(text = stringResource(R.string.delivery_status_pending))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignPlaceholderDialog(
    placeholderItem: DeliveryItem?,
    targetStatus: String?,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, (Result<Unit>) -> Unit) -> Unit,
    onCreateCustomer: (String, String, String, (Result<String>) -> Unit) -> Unit,
) {
    var shownItem by remember { mutableStateOf(placeholderItem) }
    var shownStatus by remember { mutableStateOf(targetStatus) }
    SideEffect {
        if (placeholderItem != null) shownItem = placeholderItem
        if (targetStatus != null) shownStatus = targetStatus
    }
    val effectiveItem = placeholderItem ?: shownItem
    val effectiveStatus = targetStatus ?: shownStatus
    var busy by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = placeholderItem != null && targetStatus != null,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        val placeholderItem = effectiveItem ?: return@CourierModalBottomSheet
        val targetStatus = effectiveStatus ?: return@CourierModalBottomSheet
    val remaining = placeholderItem.delivery.packages.toIntOrNull() ?: 1
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by remember(placeholderItem.delivery.id, targetStatus) { mutableStateOf<String?>(null) }
    var count by remember(placeholderItem.delivery.id, targetStatus) { mutableIntStateOf(1) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val genericError = stringResource(R.string.session_error_generic)
    val quickAddInvalid = stringResource(R.string.incoming_quick_add_invalid)

    val filtered = remember(customers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            customers
        } else {
            customers.filter { customer ->
                customer.name.lowercase().contains(q) ||
                    customer.address.lowercase().contains(q) ||
                    customer.phoneNumber.orEmpty().lowercase().contains(q)
            }
        }
    }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.incoming_assign_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !busy) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_session_close),
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.incoming_assign_to_status,
                                    deliveryStatusText(targetStatus),
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.incoming_placeholder_remaining, remaining),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (showQuickAdd) {
                    var qName by rememberSaveable { mutableStateOf("") }
                    var qPhone by rememberSaveable { mutableStateOf("") }
                    var qAddress by rememberSaveable { mutableStateOf("") }
                    Text(
                        text = stringResource(R.string.incoming_new_customer),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = qName,
                        onValueChange = { qName = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.incoming_new_customer_name)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        enabled = !busy,
                    )
                    OutlinedTextField(
                        value = qPhone,
                        onValueChange = { qPhone = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.incoming_new_customer_phone)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        enabled = !busy,
                    )
                    OutlinedTextField(
                        value = qAddress,
                        onValueChange = { qAddress = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.incoming_new_customer_address)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        enabled = !busy,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showQuickAdd = false }, enabled = !busy) {
                            Text(stringResource(R.string.session_cancel))
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (busy) return@Button
                                if (qName.isBlank() || qAddress.isBlank()) {
                                    error = quickAddInvalid
                                    return@Button
                                }
                                busy = true
                                error = null
                                onCreateCustomer(qName, qPhone, qAddress) { result ->
                                    busy = false
                                    result.onSuccess { newId ->
                                        selectedId = newId
                                        showQuickAdd = false
                                    }
                                    result.onFailure { error = it.message ?: genericError }
                                }
                            },
                            enabled = !busy,
                            shape = CircleShape,
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(stringResource(R.string.incoming_quick_add_save))
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.incoming_assign_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = { Text(stringResource(R.string.session_assignment_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                            )
                        },
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.incoming_no_customers),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(CourierSpacing.lg),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        items(filtered, key = { it.id }) { customer ->
                            val selected = customer.id == selectedId
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !busy) {
                                        selectedId = customer.id
                                        error = null
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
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
                                                text = customer.name.trim().firstOrNull()?.uppercase() ?: "?",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        Text(
                                            text = customer.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (customer.address.isNotBlank()) {
                                            Text(
                                                text = customer.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showQuickAdd = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.incoming_new_customer))
                    }
                }

                val currentError = error
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.incoming_assign_count_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.incoming_placeholder_remaining, remaining),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (count >= remaining) {
                            Text(
                                text = stringResource(R.string.incoming_assign_all_warning),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    PackageStepper(
                        packages = count,
                        min = 1,
                        enabled = !busy,
                        onChange = { count = it.coerceIn(1, remaining) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, enabled = !busy) {
                        Text(stringResource(R.string.session_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val id = selectedId ?: return@Button
                            if (busy) return@Button
                            busy = true
                            error = null
                            onConfirm(id, count, targetStatus) { result ->
                                busy = false
                                result.onFailure { error = it.message ?: genericError }
                            }
                        },
                        enabled = !busy && selectedId != null,
                        shape = CircleShape,
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.incoming_assign_confirm))
                        }
                    }
                }
            }
    }
}

private data class SplitRequest(
    val deliveryId: String,
    val customerName: String,
    val currentPackages: Int,
    val currentStatus: String,
    val targetStatus: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SplitDeliveryDialog(
    request: SplitRequest?,
    onDismiss: () -> Unit,
    onConfirm: (Int, (Result<Unit>) -> Unit) -> Unit,
) {
    var shownRequest by remember { mutableStateOf(request) }
    SideEffect { if (request != null) shownRequest = request }
    val effectiveRequest = request ?: shownRequest
    var busy by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = request != null,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        val request = effectiveRequest ?: return@CourierModalBottomSheet
        var splitCount by remember(request.deliveryId, request.targetStatus) {
            mutableStateOf((request.currentPackages + 1) / 2)
        }
        val targetLabel = deliveryStatusText(request.targetStatus)
        val currentLabel = deliveryStatusText(request.currentStatus)
        val haptic = LocalHapticFeedback.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(CourierSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.delivery_split_title, targetLabel),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = request.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.delivery_split_desc,
                        request.currentPackages,
                        targetLabel,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    RepeatStepperButton(
                        icon = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.cd_session_decrease),
                        enabled = !busy && splitCount > 1,
                        onStep = { if (splitCount > 1) splitCount -= 1 },
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(72.dp),
                    ) {
                        Text(
                            text = splitCount.toString(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.delivery_split_quantity),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RepeatStepperButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_session_increase),
                        enabled = !busy && splitCount < request.currentPackages,
                        onStep = { if (splitCount < request.currentPackages) splitCount += 1 },
                    )
                }
                Text(
                    text = stringResource(
                        R.string.delivery_split_remainder,
                        request.currentPackages - splitCount,
                        currentLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(R.string.session_cancel))
                }
                Button(
                    onClick = {
                        if (busy) return@Button
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        busy = true
                        onConfirm(splitCount) { busy = false }
                    },
                    enabled = !busy && splitCount >= 1,
                ) {
                    Text(stringResource(R.string.delivery_split_confirm))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeliveryEditDialog(
    item: DeliveryItem?,
    onDismiss: () -> Unit,
    onSave: (String, Int, (Result<Unit>) -> Unit) -> Unit,
    onDelete: ((Result<Unit>) -> Unit) -> Unit,
    onSplitStatusChange: (String) -> Unit = {},
) {
    var shownItem by remember { mutableStateOf(item) }
    SideEffect { if (item != null) shownItem = item }
    val effectiveItem = item ?: shownItem
    var saving by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = item != null,
        onDismissRequest = { if (!saving) onDismiss() },
    ) {
        val item = effectiveItem ?: return@CourierModalBottomSheet
        var status by remember(item.delivery.id) { mutableStateOf(item.delivery.status) }
        var packages by remember(item.delivery.id) {
            mutableStateOf((item.delivery.packages.toIntOrNull() ?: 1).coerceAtLeast(1))
        }
        var error by remember { mutableStateOf<String?>(null) }
        var confirmDelete by remember { mutableStateOf(false) }
        val genericError = stringResource(R.string.session_error_generic)
        val haptic = LocalHapticFeedback.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(CourierSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.delivery_edit_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (item.customerAddress.isNotBlank()) {
                        Text(
                            text = item.customerAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.delivery_status_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DELIVERY_STATUSES.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); status = option; error = null },
                            label = { Text(deliveryStatusText(option)) },
                            enabled = !saving,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.delivery_packages_label),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                    )
                    PackageStepper(
                        packages = packages,
                        min = 1,
                        enabled = !saving,
                        onChange = { packages = it; error = null },
                    )
                }

                val currentError = error
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                TextButton(
                    onClick = { confirmDelete = true },
                    enabled = !saving,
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
                    Text(stringResource(R.string.delivery_delete))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, enabled = !saving) {
                    Text(stringResource(R.string.session_cancel))
                }
                Button(
                onClick = {
                    if (saving) return@Button
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val originalPackages = item.delivery.packages.toIntOrNull() ?: 1
                    if (status != item.delivery.status && originalPackages > 1) {
                        onSplitStatusChange(status)
                    } else {
                        saving = true
                        error = null
                        onSave(status, packages) { result ->
                            saving = false
                            result.onFailure { error = it.message ?: genericError }
                        }
                    }
                },
                enabled = !saving,
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.delivery_save))
                }
                }
            }
        }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delivery_delete_title)) },
            text = { Text(stringResource(R.string.delivery_delete_body)) },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        confirmDelete = false
                        saving = true
                        error = null
                        onDelete { result ->
                            saving = false
                            result.onFailure { error = it.message ?: genericError }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.session_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    enabled = !saving,
                ) {
                    Text(stringResource(R.string.session_cancel))
                }
            },
        )
    }
    }
}

@Composable
private fun deliveryStatusText(status: String): String = stringResource(
    when (status) {
        SessionRepository.STATUS_DELIVERED -> R.string.delivery_status_delivered
        SessionRepository.STATUS_RETURNED -> R.string.delivery_status_returned
        SessionRepository.STATUS_RESCHEDULED -> R.string.delivery_status_rescheduled
        else -> R.string.delivery_status_pending
    },
)

/** Month grid cells (null = blank), padded to whole weeks. */
internal fun buildMonthGrid(
    month: YearMonth,
    firstDayOfWeek: DayOfWeek,
): List<LocalDate?> {
    val first = month.atDay(1)
    val offset = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val total = ((offset + days.size + 6) / 7) * 7
    return List(offset) { null } + days + List(total - offset - days.size) { null }
}

/** Parses the two time fields; blank/invalid parts fall back to [fallback]. */
internal fun parseTimeFields(hourText: String, minuteText: String, fallback: LocalTime): LocalTime {
    val hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: fallback.hour
    val minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: fallback.minute
    return LocalTime.of(hour, minute)
}

/**
 * Shared in-brand shell for the date/time picker dialogs: tonal
 * surface + hairline border (same language as CourierCard/sheets),
 * small uppercase title, Cancel/confirm footer.
 */
@Composable
private fun CourierPickerDialogShell(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    busy: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title.uppercase(locale),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !busy) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_session_close),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss, enabled = !busy) {
                        Text(stringResource(R.string.session_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onConfirm, enabled = confirmEnabled && !busy) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(confirmLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionDateDialog(
    title: String,
    initialDate: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, (Result<Unit>) -> Unit) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val initial = remember(initialDate) {
        runCatching { LocalDate.parse(initialDate.trim()) }.getOrDefault(LocalDate.now())
    }
    var selected by remember(initialDate) { mutableStateOf(initial) }
    var visibleMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initial)) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val genericError = stringResource(R.string.session_error_generic)
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val today = LocalDate.now()

    CourierPickerDialogShell(
        title = title,
        confirmLabel = confirmLabel,
        onDismiss = onDismiss,
        busy = saving,
        onConfirm = {
            if (saving) return@CourierPickerDialogShell
            saving = true
            error = null
            onConfirm(selected.toString()) { result ->
                saving = false
                result.onFailure { error = it.message ?: genericError }
            }
        },
    ) {
        Text(
            text = formatSessionDate(selected.toString(), locale),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                enabled = !saving,
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.earnings_period_prev),
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = visibleMonth.format(
                    java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", locale),
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                enabled = !saving,
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.earnings_period_next),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            val weekdayFmt = java.time.format.DateTimeFormatter.ofPattern("EE", locale)
            (0..6).forEach { offset ->
                Text(
                    text = firstDayOfWeek.plus(offset.toLong()).format(weekdayFmt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            buildMonthGrid(visibleMonth, firstDayOfWeek).chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        Box(
                            modifier = Modifier.weight(1f).height(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (date != null) {
                                val isSelected = date == selected
                                val isToday = date == today
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                androidx.compose.ui.graphics.Color.Transparent
                                            },
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(enabled = !saving) { selected = date },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    val now = LocalDate.now()
                    selected = now
                    visibleMonth = YearMonth.from(now)
                },
                enabled = !saving,
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.picker_today))
            }
        }
        val currentError = error
        if (!currentError.isNullOrBlank()) {
            Text(
                text = currentError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SessionTimePickerDialog(
    initialTime: LocalTime,
    title: String,
    confirmLabel: String,
    busy: Boolean = false,
    error: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    var hourText by remember(initialTime) {
        mutableStateOf(String.format("%02d", initialTime.hour))
    }
    var minuteText by remember(initialTime) {
        mutableStateOf(String.format("%02d", initialTime.minute))
    }
    var focusedHour by remember { mutableStateOf(true) }

    fun step(delta: Int) {
        if (focusedHour) {
            val next = (((hourText.toIntOrNull() ?: initialTime.hour) + delta) % 24 + 24) % 24
            hourText = String.format("%02d", next)
        } else {
            val next = (((minuteText.toIntOrNull() ?: initialTime.minute) + delta) % 60 + 60) % 60
            minuteText = String.format("%02d", next)
        }
    }

    CourierPickerDialogShell(
        title = title,
        confirmLabel = confirmLabel,
        onDismiss = onDismiss,
        busy = busy,
        onConfirm = { onConfirm(parseTimeFields(hourText, minuteText, initialTime)) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PickerTimeField(
                value = hourText,
                focused = focusedHour,
                onFocus = { focusedHour = true },
                onValueChange = { changed ->
                    hourText = changed
                    if (changed.length == 2) focusedHour = false
                },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = ":",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            PickerTimeField(
                value = minuteText,
                focused = !focusedHour,
                onFocus = { focusedHour = false },
                onValueChange = { minuteText = it },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(onClick = { step(-1) }, enabled = !busy) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = stringResource(R.string.cd_session_decrease),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(24.dp))
            IconButton(onClick = { step(1) }, enabled = !busy) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_session_increase),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    val now = LocalTime.now()
                    hourText = String.format("%02d", now.hour)
                    minuteText = String.format("%02d", now.minute)
                },
                enabled = !busy,
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.picker_now))
            }
        }
        if (!error.isNullOrBlank()) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun PickerTimeField(
    value: String,
    focused: Boolean,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focused) {
        if (focused) runCatching { focusRequester.requestFocus() }
    }
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onFocus,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (focused) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        border = BorderStroke(
            if (focused) 2.dp else 1.dp,
            if (focused) scheme.primary else scheme.outlineVariant,
        ),
    ) {
        BasicTextField(
            value = value,
            onValueChange = { changed ->
                onValueChange(changed.filter { it.isDigit() }.take(2))
            },
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onFocus() },
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            cursorBrush = SolidColor(scheme.primary),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    inner()
                }
            },
        )
    }
}

@Composable
private fun TimeEditDialog(
    title: String,
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String, (Result<Unit>) -> Unit) -> Unit,
) {
    val initial = remember(initialTime) {
        runCatching { LocalTime.parse(initialTime.trim(), TIME_FORMATTER) }
            .getOrDefault(LocalTime.now())
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val genericError = stringResource(R.string.session_error_generic)

    SessionTimePickerDialog(
        initialTime = initial,
        title = title,
        confirmLabel = stringResource(R.string.session_save),
        busy = saving,
        error = error,
        onDismiss = onDismiss,
    ) { picked ->
        saving = true
        error = null
        onConfirm(picked.format(TIME_FORMATTER)) { result ->
            saving = false
            result.onFailure { error = it.message ?: genericError }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIncomingDialog(
    show: Boolean,
    sessionDate: String,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, List<PackageAssignment>, Int, (Result<String>) -> Unit) -> Unit,
) {
    var saving by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!saving) onDismiss() },
    ) {
        var timeText by rememberSaveable {
            mutableStateOf(LocalTime.now().format(TIME_FORMATTER))
        }
        var placeholderCount by remember { mutableIntStateOf(0) }
        var assignments by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
        var showTimePicker by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val genericError = stringResource(R.string.session_error_generic)
        val invalidTime = stringResource(R.string.incoming_time_invalid)
        val needCustomer = stringResource(R.string.incoming_need_customer_or_placeholder)
        Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.incoming_new_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !saving) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_session_close),
                        )
                    }
                }

                OutlinedTextField(
                    value = timeText,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = { Text(stringResource(R.string.incoming_time_label)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    trailingIcon = {
                        IconButton(onClick = { showTimePicker = true }, enabled = !saving) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = stringResource(R.string.cd_incoming_pick_time),
                            )
                        }
                    },
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(CourierSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.incoming_placeholder_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.incoming_placeholder_desc),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        PackageStepper(
                            packages = placeholderCount,
                            min = 0,
                            enabled = !saving,
                            onChange = { placeholderCount = it; error = null },
                        )
                    }
                }

                if (customers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.incoming_no_customers),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    CustomerAssignmentPicker(
                        customers = customers,
                        assignments = assignments,
                        onAssignmentsChange = { assignments = it; error = null },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                }

                val currentError = error
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss, enabled = !saving) {
                        Text(stringResource(R.string.session_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (saving) return@Button
                            val millis = parseSessionDateTime(sessionDate, timeText)
                            if (millis == null) {
                                error = invalidTime
                                return@Button
                            }
                            val selected = assignments
                                .filterValues { it > 0 }
                                .map { (customerId, packages) ->
                                    PackageAssignment(customerId = customerId, packages = packages)
                                }
                            if (selected.isEmpty() && placeholderCount == 0) {
                                error = needCustomer
                                return@Button
                            }
                            saving = true
                            error = null
                            onConfirm(millis, selected, placeholderCount) { result ->
                                saving = false
                                result.onFailure { error = it.message ?: genericError }
                            }
                        },
                        enabled = !saving,
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.incoming_add))
                        }
                    }
                }
            }

    if (showTimePicker) {
        SessionTimePickerDialog(
            initialTime = runCatching { LocalTime.parse(timeText.trim(), TIME_FORMATTER) }
                .getOrDefault(LocalTime.now()),
            title = stringResource(R.string.incoming_time_label),
            confirmLabel = stringResource(R.string.session_ok),
            onDismiss = { showTimePicker = false },
        ) { picked ->
            timeText = picked.format(TIME_FORMATTER)
            error = null
            showTimePicker = false
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDeliveriesDialog(
    show: Boolean,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onConfirm: (List<PackageAssignment>, (Result<List<String>>) -> Unit) -> Unit,
) {
    var saving by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!saving) onDismiss() },
    ) {
        var assignments by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
        var error by remember { mutableStateOf<String?>(null) }
        val genericError = stringResource(R.string.session_error_generic)
        val needCustomer = stringResource(R.string.session_assignment_need_one)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.delivery_add_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !saving) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_session_close),
                        )
                    }
                }

                if (customers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.incoming_no_customers),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    CustomerAssignmentPicker(
                        customers = customers,
                        assignments = assignments,
                        onAssignmentsChange = { assignments = it; error = null },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                }

                val currentError = error
                if (!currentError.isNullOrBlank()) {
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss, enabled = !saving) {
                        Text(stringResource(R.string.session_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (saving) return@Button
                            val selected = assignments
                                .filterValues { it > 0 }
                                .map { (customerId, packages) ->
                                    PackageAssignment(customerId = customerId, packages = packages)
                                }
                            if (selected.isEmpty()) {
                                error = needCustomer
                                return@Button
                            }
                            saving = true
                            error = null
                            onConfirm(selected) { result ->
                                saving = false
                                result.onFailure { error = it.message ?: genericError }
                            }
                        },
                        enabled = !saving,
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.delivery_add))
                        }
                    }
                }
            }
        }
}

@Composable
private fun CustomerAssignmentPicker(
    customers: List<CustomerEntity>,
    assignments: Map<String, Int>,
    onAssignmentsChange: (Map<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(customers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            customers
        } else {
            customers.filter { customer ->
                customer.name.lowercase().contains(q) ||
                    customer.address.lowercase().contains(q) ||
                    customer.phoneNumber.orEmpty().lowercase().contains(q)
            }
        }
    }
    val selectedCustomers = assignments.count { it.value > 0 }
    val selectedPackages = assignments.values.sumOf { it.coerceAtLeast(0) }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            placeholder = { Text(stringResource(R.string.session_assignment_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_session_search),
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_session_clear_search),
                        )
                    }
                }
            },
        )
        Text(
            text = stringResource(
                R.string.session_assignment_selected,
                selectedCustomers,
                selectedPackages,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.session_assignment_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(filtered, key = { it.id }) { customer ->
                    val count = assignments[customer.id] ?: 0
                    CustomerAssignmentRow(
                        customer = customer,
                        count = count,
                        onDecrease = {
                            val next = assignments.toMutableMap()
                            if (count <= 1) next.remove(customer.id) else next[customer.id] = count - 1
                            onAssignmentsChange(next)
                        },
                        onIncrease = {
                            val next = assignments.toMutableMap()
                            next[customer.id] = count + 1
                            onAssignmentsChange(next)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerAssignmentRow(
    customer: CustomerEntity,
    count: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (customer.address.isNotBlank()) {
                    Text(
                        text = customer.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PackageStepper(
                packages = count,
                min = 0,
                onChange = { next ->
                    if (next < count) onDecrease() else onIncrease()
                },
            )
        }
    }
}

/**
 * Stepper button with long-press repeat: tap steps once; holding for
 * [LONG_PRESS_DELAY_MS] then repeats every [REPEAT_INTERVAL_MS] until
 * release (with a haptic tick when the repeat starts).
 */
@Composable
private fun RepeatStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    var pressInteraction by remember { mutableStateOf<PressInteraction.Press?>(null) }

    Box(
        modifier = modifier
            .size(48.dp)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
                if (!enabled) disabled()
                stateDescription = ""
            }
            .indication(interactionSource, ripple(bounded = true))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        if (!currentEnabled) return@detectTapGestures
                        pressed = true
                        val press = PressInteraction.Press(offset)
                        pressInteraction = press
                        scope.launch { interactionSource.emit(press) }
                        val job = scope.launch {
                            delay(LONG_PRESS_DELAY_MS)
                            if (pressed && currentEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                while (pressed && currentEnabled) {
                                    currentOnStep()
                                    delay(REPEAT_INTERVAL_MS)
                                }
                            }
                        }
                        try {
                            awaitRelease()
                        } finally {
                            pressed = false
                            job.cancel()
                            pressInteraction?.let { interaction ->
                                scope.launch {
                                    interactionSource.emit(PressInteraction.Release(interaction))
                                }
                            }
                            pressInteraction = null
                        }
                    },
                    onTap = {
                        if (currentEnabled) currentOnStep()
                    },
                    onLongPress = { /* repeat handled in onPress; presence suppresses tap */ },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
    }
}

private const val LONG_PRESS_DELAY_MS = 380L
private const val REPEAT_INTERVAL_MS = 90L

@Composable
private fun PackageStepper(
    packages: Int,
    min: Int,
    enabled: Boolean = true,
    onChange: (Int) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RepeatStepperButton(
            icon = Icons.Outlined.Remove,
            contentDescription = stringResource(R.string.cd_session_decrease),
            enabled = enabled && packages > min,
            onStep = { if (packages > min) onChange(packages - 1) },
        )
        Text(
            text = packages.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )
        RepeatStepperButton(
            icon = Icons.Outlined.Add,
            contentDescription = stringResource(R.string.cd_session_increase),
            enabled = enabled,
            onStep = { onChange(packages + 1) },
        )
    }
}

private fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(TIME_FORMATTER)

internal fun formatSessionDate(date: String, locale: Locale): String {
    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return date
    return parsed.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale))
}

private fun parseSessionDateTime(date: String, timeText: String): Long? {
    val time = runCatching { LocalTime.parse(timeText.trim(), TIME_FORMATTER) }.getOrNull()
        ?: return null
    val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
    return day.atTime(time)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}
