package com.anfaro.courier.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeRoute(
    onOpenSessions: () -> Unit = {},
    onAddCustomer: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenEarnings: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenClusters: () -> Unit = {},
    onOpenSession: (String) -> Unit = {},
    onOpenMap: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        isSyncing = isSyncing,
        onRefreshSync = viewModel::refreshSync,
        onToggleDelivered = viewModel::toggleDelivered,
        onOpenSessions = onOpenSessions,
        onAddCustomer = onAddCustomer,
        onOpenGallery = onOpenGallery,
        onOpenEarnings = onOpenEarnings,
        onOpenCustomers = onOpenCustomers,
        onOpenClusters = onOpenClusters,
        onOpenSession = onOpenSession,
        onOpenMap = onOpenMap,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    isSyncing: Boolean = false,
    onRefreshSync: () -> Unit = {},
    onToggleDelivered: (TodayDeliveryItem) -> Unit = {},
    onOpenSessions: () -> Unit = {},
    onAddCustomer: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenEarnings: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenClusters: () -> Unit = {},
    onOpenSession: (String) -> Unit = {},
    onOpenMap: () -> Unit = {},
) {
    val tokens = LocalCourierTokens.current
    val jakarta = remember { ZoneId.of("Asia/Jakarta") }
    val now = remember { LocalTime.now(jakarta) }
    val greetingRes = when {
        now.hour < 11 -> R.string.home_greeting_morning
        now.hour < 18 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(locale) {
        java.time.ZonedDateTime.now(jakarta).format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale),
        )
    }
    var showAllVisits by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Greeting hero card
        item {
            val timeIcon = when {
                now.hour < 11 -> Icons.Outlined.WbSunny
                now.hour < 18 -> Icons.Outlined.WbCloudy
                else -> Icons.Outlined.NightsStay
            }
            val displayName = state.userName.ifBlank { "User" }
            CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(0)) {
                Column(
                    modifier = Modifier.padding(CourierSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = dateText.uppercase(locale),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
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
                                    imageVector = timeIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(greetingRes))
                            append(", ")
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                append(displayName)
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (state.pendingChanges > 0) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                            },
                            contentColor = if (state.pendingChanges > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (state.pendingChanges > 0) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.pendingChanges > 0) {
                                        Icons.Outlined.Refresh
                                    } else {
                                        Icons.Outlined.DoneAll
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (state.pendingChanges > 0) {
                                        stringResource(R.string.home_pending_changes, state.pendingChanges)
                                    } else {
                                        stringResource(R.string.today_synced)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            IconButton(onClick = onRefreshSync, enabled = !isSyncing) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.home_sync_title),
                                        tint = tokens.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Next incoming today
        state.nextIncoming?.let { next ->
            item {
                NextIncomingCard(
                    item = next,
                    locale = locale,
                    onOpen = { onOpenSession(next.sessionId) },
                    modifier = Modifier.staggeredEnter(1),
                )
            }
        }

        // Pending deliveries today
        item {
            Row(
                modifier = Modifier.staggeredEnter(2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionHeader(
                    title = stringResource(R.string.today_pending_deliveries).uppercase(locale),
                    modifier = Modifier.weight(1f),
                )
                if (state.pendingDeliveries.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = state.pendingDeliveries.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        if (state.pendingDeliveries.isEmpty()) {
            item {
                CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(3)) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.tertiary,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.today_all_caught_up),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                            )
                            Text(
                                text = if (state.todayTotal == 0) {
                                    stringResource(R.string.today_no_deliveries)
                                } else {
                                    stringResource(R.string.today_no_pending)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }
            }
        } else {
            items(state.pendingDeliveries, key = { "today-" + it.deliveryId }) { item ->
              Box(modifier = Modifier.fillMaxWidth().animateItem()) {
                PendingDeliveryRow(
                    item = item,
                    locale = locale,
                    onToggleDelivered = { onToggleDelivered(item) },
                    onOpen = { onOpenSession(item.sessionId) },
                )
              }
            }
        }

        // Quick actions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEnter(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenSessions,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.today_add_incoming))
                }
                OutlinedButton(
                    onClick = onOpenMap,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Icon(imageVector = Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.today_open_route))
                }
            }
        }

        // Earnings (compact)
        item {
            EarningsMiniCard(
                state = state,
                onClick = onOpenEarnings,
                modifier = Modifier.staggeredEnter(5),
            )
        }

        // Stats mini row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEnter(6),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniStatCard(
                    label = stringResource(R.string.home_stat_customers),
                    value = state.customerCount,
                    icon = Icons.Outlined.Groups,
                    onClick = onOpenCustomers,
                    modifier = Modifier.weight(1f),
                )
                MiniStatCard(
                    label = stringResource(R.string.home_stat_clusters),
                    value = state.clusterCount,
                    icon = Icons.Outlined.Place,
                    onClick = onOpenClusters,
                    modifier = Modifier.weight(1f),
                )
                MiniStatCard(
                    label = stringResource(R.string.home_stat_visits),
                    value = state.visitCount,
                    icon = Icons.Outlined.Check,
                    onClick = onOpenCustomers,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Recent visits
        item {
            Column(
                modifier = Modifier.staggeredEnter(7),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_recent_visits),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                )
                if (state.recentVisits.isEmpty()) {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.home_no_visits_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                } else {
                    val visible = if (showAllVisits) state.recentVisits else state.recentVisits.take(3)
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            visible.forEachIndexed { index, visit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier.size(32.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                                        contentColor = MaterialTheme.colorScheme.tertiary,
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = visit.customerName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatVisitDate(visit.visitedAt, locale),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                        )
                                    }
                                    if (!visit.notes.isNullOrBlank()) {
                                        Text(
                                            text = visit.notes.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 80.dp),
                                        )
                                    }
                                }
                                if (index < visible.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(tokens.cardBorder.copy(alpha = 0.6f)),
                                    )
                                }
                            }
                            if (state.recentVisits.size > 3) {
                                Text(
                                    text = stringResource(
                                        if (showAllVisits) R.string.home_show_less else R.string.home_show_more,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAllVisits = !showAllVisits }
                                        .padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
private fun NextIncomingCard(
    item: NextIncomingItem,
    locale: Locale,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(CourierSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.today_next_incoming).uppercase(locale),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
                Text(
                    text = formatTimeOfDay(item.timeMillis),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            LinearProgressIndicator(
                progress = {
                    if (item.total > 0) item.delivered.toFloat() / item.total.toFloat() else 0f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${item.delivered}/${item.total} ${stringResource(R.string.today_packages)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Button(onClick = onOpen, shape = CircleShape) {
                    Text(stringResource(R.string.today_open))
                }
            }
        }
    }
}

@Composable
private fun PendingDeliveryRow(
    item: TodayDeliveryItem,
    locale: Locale,
    onToggleDelivered: () -> Unit,
    onOpen: () -> Unit,
) {
    val tokens = LocalCourierTokens.current
    CourierCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.customerName.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.customerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.customerAddress.isNotBlank()) {
                    Text(
                        text = item.customerAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${formatTimeOfDay(item.incomingTime)} · ${item.packages} ${stringResource(R.string.today_packages)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 2.dp,
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onToggleDelivered, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun EarningsMiniCard(
    state: HomeUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    if (state.earningsDelivered > 0) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
            shadowElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(CourierSpacing.xl),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_current_earnings).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = formatRupiahHome(state.earningsTotal),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.earnings_total_delivered, state.earningsDelivered, state.earningsDelivered),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                .clickable(onClick = onClick)
                .padding(CourierSpacing.xl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.earnings_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    )
                    Text(
                        text = stringResource(R.string.home_current_earnings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = stringResource(R.string.home_track_performance),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 4.dp,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payment,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = tokens.textPrimary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = tokens.textPrimary,
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatRupiahHome(amount: Long): String =
    "Rp " + String.format(Locale("in", "ID"), "%,d", amount)

private fun formatTimeOfDay(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("id-ID")))

private fun formatVisitDate(millis: Long, locale: Locale): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(DateTimeFormatter.ofPattern("d MMM HH:mm", locale))
