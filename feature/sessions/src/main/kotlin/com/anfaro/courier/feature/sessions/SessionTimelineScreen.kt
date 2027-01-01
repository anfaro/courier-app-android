package com.anfaro.courier.feature.sessions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.data.model.TimelineMapData
import com.anfaro.courier.core.data.model.TimelineMapStop
import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import com.anfaro.courier.core.designsystem.components.CourierDetailBarAction
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Derivation (pure, unit-tested)
// ---------------------------------------------------------------------------

/** A recorded stop more than this many minutes after the previous
 *  recorded stop is marked as a late record. */
internal const val LATE_RECORD_THRESHOLD_MINUTES = 120L

/**
 * Distance label for a leg/total: whole meters under 1 km (so short
 * hops read precisely), one-decimal km at or above it. Values that
 * round up to 1000 m fall through to the km form.
 */
internal fun formatTimelineDistance(km: Double, locale: Locale): String {
    val meters = (km * 1000).roundToInt()
    return if (meters < 1000) {
        "≈$meters m"
    } else {
        String.format(locale, "≈%.1f km", km)
    }
}

/** Legs at or over this distance are marked as informational long jumps. */
internal const val LONG_JUMP_MIN_KM = 5.0

internal data class TimelineStopData(
    val item: DeliveryItem,
    val incomingOrder: Int,
    val customer: CustomerEntity?,
    val stopIndex: Int,
    val legMinutes: Long?,
    val legKm: Double?,
    val isLongestPause: Boolean,
    val legSeconds: Long? = null,
    val isLateRecord: Boolean = false,
    val isNoLocation: Boolean = false,
    val isSameCustomer: Boolean = false,
    val isLongJump: Boolean = false,
)

internal sealed interface TimelineRow {
    data class IncomingNode(
        val incoming: IncomingSummary,
        val order: Int,
    ) : TimelineRow

    data class Stop(val stop: TimelineStopData) : TimelineRow

    data object UnrecordedHeader : TimelineRow
}

internal data class SessionTimelineData(
    val rows: List<TimelineRow>,
    val recordedStops: Int,
    val totalStops: Int,
    val spanMinutes: Long?,
    val totalKm: Double?,
    val longestPauseMinutes: Long?,
    val deliveredPackages: Int,
    val totalPackages: Int,
)

internal fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
}

/**
 * Builds the chronological day timeline for a finalized session:
 * incoming nodes at their creation time, recorded stops (statusAt set)
 * in real time order with leg duration/distance from the previous
 * recorded stop, then unrecorded stops in intake order.
 */
internal fun buildSessionTimeline(detail: SessionDetailUiState): SessionTimelineData {
    val session = detail.session
    val orderedIncomings = detail.incomings.sortedWith(
        compareBy({ it.incoming.time }, { it.incoming.createdAt ?: 0L }, { it.incoming.id }),
    )
    val orderByIncomingId = orderedIncomings.mapIndexed { index, summary ->
        summary.incoming.id to index
    }.toMap()
    val customerById = detail.customers.associateBy { it.id }

    val allStops = orderedIncomings.flatMap { summary ->
        detail.deliveriesByIncoming[summary.incoming.id].orEmpty().map { item ->
            Triple(summary, orderByIncomingId.getValue(summary.incoming.id), item)
        }
    }
    val recorded = allStops
        .filter { it.third.delivery.statusAt != null }
        .sortedWith(
            compareBy<Triple<IncomingSummary, Int, DeliveryItem>> { it.third.delivery.statusAt }
                .thenBy { it.second }
                .thenBy { it.third.delivery.createdAt ?: 0L }
                .thenBy { it.third.delivery.id },
        )
    val unrecorded = allStops
        .filter { it.third.delivery.statusAt == null }
        .sortedWith(
            compareBy<Triple<IncomingSummary, Int, DeliveryItem>> { it.second }
                .thenBy { it.third.delivery.createdAt ?: 0L }
                .thenBy { it.third.delivery.id },
        )

    fun pinOf(item: DeliveryItem): Pair<Double, Double>? {
        if (PlaceholderCustomer.isPlaceholder(item.delivery.customerId)) return null
        val customer = customerById[item.delivery.customerId] ?: return null
        if (SystemCustomers.isSystemCustomer(customer)) return null
        val lat = customer.latitude?.toDoubleOrNull() ?: return null
        val lng = customer.longitude?.toDoubleOrNull() ?: return null
        return lat to lng
    }

    val stops = recorded.mapIndexed { index, (_, order, item) ->
        val prev = recorded.getOrNull(index - 1)?.third
        val legMinutes = if (prev != null) {
            ((item.delivery.statusAt!! - prev.delivery.statusAt!!) / 60_000L).coerceAtLeast(0L)
        } else {
            null
        }
        val legKm = if (prev != null) {
            val from = pinOf(prev)
            val to = pinOf(item)
            if (from != null && to != null) haversineKm(from.first, from.second, to.first, to.second) else null
        } else {
            null
        }
        val curStatusAt = item.delivery.statusAt!!
        val prevStatusAt = prev?.delivery?.statusAt
        val legSeconds = if (prev != null && prevStatusAt != null) {
            ((curStatusAt - prevStatusAt).coerceAtLeast(0L)) / 1000L
        } else {
            null
        }
        val kindById = SystemCustomers.kindById(customerById.values)
        val sameCustomer = prev != null &&
            prev.delivery.customerId == item.delivery.customerId &&
            !SystemCustomers.isSystemId(item.delivery.customerId, kindById)
        TimelineStopData(
            item = item,
            incomingOrder = order,
            customer = customerById[item.delivery.customerId],
            stopIndex = index + 1,
            legMinutes = legMinutes,
            legKm = legKm,
            isLongestPause = false,
            legSeconds = legSeconds,
            // Courier rule: a stop recorded more than 2h after the
            // previous recorded stop counts as a late record.
            isLateRecord = legMinutes != null && legMinutes > LATE_RECORD_THRESHOLD_MINUTES,
            isNoLocation = prev != null &&
                !SystemCustomers.isSystemId(item.delivery.customerId, kindById) &&
                !SystemCustomers.isSystemId(prev.delivery.customerId, kindById) &&
                (pinOf(prev) == null || pinOf(item) == null),
            isSameCustomer = sameCustomer,
            isLongJump = legKm != null && legKm >= LONG_JUMP_MIN_KM,
        )
    }.let { list ->
        val maxLeg = list.mapNotNull { it.legMinutes }.maxOrNull()
        if (maxLeg == null || maxLeg < 20L) {
            list
        } else {
            var marked = false
            list.map { stop ->
                if (!marked && stop.legMinutes == maxLeg) {
                    marked = true
                    stop.copy(isLongestPause = true)
                } else {
                    stop
                }
            }
        }
    }

    val rows = mutableListOf<TimelineRow>()
    val introduced = mutableSetOf<String>()
    fun incomingNode(summary: IncomingSummary) {
        if (introduced.add(summary.incoming.id)) {
            rows += TimelineRow.IncomingNode(summary, orderByIncomingId.getValue(summary.incoming.id))
        }
    }

    // Merge incoming creations and recorded stops chronologically
    // (incoming nodes win ties so a batch is introduced before its
    // first stop at the same instant).
    val incomingById = orderedIncomings.associateBy { it.incoming.id }
    val events = mutableListOf<Triple<Long, Int, Int>>()
    orderedIncomings.forEachIndexed { index, summary ->
        events += Triple(summary.incoming.time, 0, index)
    }
    recorded.forEachIndexed { index, (_, _, item) ->
        events += Triple(item.delivery.statusAt!!, 1, index)
    }
    events.sortWith(compareBy({ it.first }, { it.second }, { it.third }))
    events.forEach { (_, kind, index) ->
        if (kind == 0) {
            incomingNode(orderedIncomings[index])
        } else {
            val item = recorded[index].third
            incomingById[item.delivery.incomingId]?.let { incomingNode(it) }
            rows += TimelineRow.Stop(stops[index])
        }
    }

    if (unrecorded.isNotEmpty()) {
        rows += TimelineRow.UnrecordedHeader
        unrecorded.forEach { (summary, order, item) ->
            incomingNode(summary)
            rows += TimelineRow.Stop(
                TimelineStopData(
                    item = item,
                    incomingOrder = order,
                    customer = customerById[item.delivery.customerId],
                    stopIndex = 0,
                    legMinutes = null,
                    legKm = null,
                    isLongestPause = false,
                ),
            )
        }
    }

    val firstTime = session?.createdAt?.takeIf { it > 0L }
        ?: orderedIncomings.firstOrNull()?.incoming?.time
    val lastRecorded = recorded.lastOrNull()?.third?.delivery?.statusAt
    val spanMinutes = if (firstTime != null && lastRecorded != null && lastRecorded >= firstTime) {
        (lastRecorded - firstTime) / 60_000L
    } else {
        null
    }

    return SessionTimelineData(
        rows = rows,
        recordedStops = recorded.size,
        totalStops = allStops.size,
        spanMinutes = spanMinutes,
        totalKm = stops.mapNotNull { it.legKm }.sum().takeIf { stops.any { it.legKm != null } },
        longestPauseMinutes = stops.firstOrNull { it.isLongestPause }?.legMinutes,
        deliveredPackages = orderedIncomings.sumOf { it.deliveredPackages },
        totalPackages = orderedIncomings.sumOf { it.totalPackages },
    )
}


/**
 * Map History payload: the recorded stops of [buildSessionTimeline]
 * that carry a usable customer pin, in chronological order. Stops are
 * skipped when the customer is the placeholder singleton or the pin
 * is missing/invalid (non-finite, out of range, or 0,0) — the same
 * validity rules as the route planner's coordinate parser.
 * [TimelineMapStop.breakBefore] marks the first located stop after a
 * pin-less recorded stop so the map cuts the road line there.
 */
internal fun buildTimelineMapData(
    detail: SessionDetailUiState,
    sessionDateLabel: String,
    locale: Locale = Locale.getDefault(),
): TimelineMapData {
    val timeline = buildSessionTimeline(detail)
    val stops = timeline.rows
        .filterIsInstance<TimelineRow.Stop>()
        .map { it.stop }
        .filter { it.stopIndex > 0 && it.item.delivery.statusAt != null }
        .mapNotNull { stop ->
            val delivery = stop.item.delivery
            if (PlaceholderCustomer.isPlaceholder(delivery.customerId)) return@mapNotNull null
            val customer = stop.customer ?: return@mapNotNull null
            if (SystemCustomers.isSystemCustomer(customer)) return@mapNotNull null
            val lat = customer.latitude?.toDoubleOrNull() ?: return@mapNotNull null
            val lng = customer.longitude?.toDoubleOrNull() ?: return@mapNotNull null
            if (!lat.isFinite() || !lng.isFinite()) return@mapNotNull null
            if (lat == 0.0 || lng == 0.0) return@mapNotNull null
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return@mapNotNull null
            TimelineMapStop(
                stopIndex = stop.stopIndex,
                customerId = customer.id,
                customerName = customer.name,
                latitude = lat,
                longitude = lng,
                status = delivery.status,
                statusAt = delivery.statusAt!!,
                packages = delivery.packages.toIntOrNull() ?: 0,
                legMinutes = stop.legMinutes,
                legKm = stop.legKm,
                breakBefore = stop.stopIndex > 1 && stop.legKm == null,
            )
        }
    return TimelineMapData(
        sessionId = detail.session?.id,
        sessionDateLabel = sessionDateLabel,
        totalDistanceLabel = timeline.totalKm?.let { formatTimelineDistance(it, locale) },
        stops = stops,
        locatedStops = stops.size,
        recordedStops = timeline.recordedStops,
    )
}

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

private val TIMELINE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatTimelineTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(TIMELINE_TIME_FORMATTER)

private fun formatDurationMinutes(totalMinutes: Long): String = when {
    totalMinutes < 60 -> "${totalMinutes}m"
    else -> "${totalMinutes / 60}h ${totalMinutes % 60}m"
}

@Composable
internal fun SessionTimelineScreen(
    detail: SessionDetailUiState,
    onBack: () -> Unit,
    onOpenMap: (TimelineMapData) -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val session = detail.session
    val data = remember(detail) { buildSessionTimeline(detail) }
    val mapData = remember(detail, locale) {
        buildTimelineMapData(
            detail,
            session?.let { formatSessionDate(it.date, locale) } ?: "",
            locale,
        )
    }
    var filter by remember { mutableStateOf<String?>(null) }

    val visibleRows = remember(data, filter) {
        if (filter == null) {
            data.rows
        } else {
            val kept = mutableListOf<TimelineRow>()
            var pendingIncoming: TimelineRow.IncomingNode? = null
            var pendingHeader = false
            fun flush() {
                pendingIncoming?.let { kept += it }
                if (pendingHeader) kept += TimelineRow.UnrecordedHeader
                pendingIncoming = null
                pendingHeader = false
            }
            data.rows.forEach { row ->
                when (row) {
                    is TimelineRow.IncomingNode -> {
                        flush()
                        pendingIncoming = row
                    }
                    TimelineRow.UnrecordedHeader -> pendingHeader = true
                    is TimelineRow.Stop -> {
                        if (row.stop.item.delivery.status == filter) {
                            flush()
                            kept += row
                        }
                    }
                }
            }
            flush()
            kept
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CourierDetailAppBar(
            title = stringResource(R.string.timeline_title),
            subtitle = session?.let { formatSessionDate(it.date, locale) },
            onBack = onBack,
            backContentDescription = stringResource(R.string.session_back),
        ) {
            if (mapData.stops.isNotEmpty()) {
                CourierDetailBarAction(
                    onClick = { onOpenMap(mapData) },
                    icon = Icons.Outlined.Map,
                    contentDescription = stringResource(R.string.timeline_map_title),
                )
            }
        }

        val filters = listOf(
            null to stringResource(R.string.timeline_filter_all),
            SessionRepository.STATUS_DELIVERED to stringResource(R.string.delivery_status_delivered),
            SessionRepository.STATUS_RETURNED to stringResource(R.string.delivery_status_returned),
            SessionRepository.STATUS_RESCHEDULED to stringResource(R.string.delivery_status_rescheduled),
            SessionRepository.STATUS_PENDING to stringResource(R.string.delivery_status_pending),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { (value, label) ->
                FilterChip(
                    selected = filter == value,
                    onClick = { filter = value },
                    label = { Text(label) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "summary") {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    TimelineSummaryCard(data = data, locale = locale)
                }
            }
            itemsIndexed(visibleRows, key = { _, row ->
                when (row) {
                    is TimelineRow.IncomingNode -> "incoming-${row.incoming.incoming.id}"
                    is TimelineRow.Stop -> "stop-${row.stop.item.delivery.id}"
                    TimelineRow.UnrecordedHeader -> "unrecorded-header"
                }
            }) { index, row ->
                when (row) {
                    is TimelineRow.IncomingNode -> Box(modifier = Modifier.padding(bottom = 8.dp)) {
                        IncomingTimelineNode(row = row)
                    }
                    is TimelineRow.Stop -> {
                        // Backbone connects only between adjacent recorded
                        // stops: incoming nodes, the unrecorded header and
                        // filtered-out stops all break the line.
                        fun TimelineRow.recordedStopOrNull(): TimelineStopData? =
                            (this as? TimelineRow.Stop)?.stop?.takeIf { it.stopIndex > 0 }
                        val connectsAbove = visibleRows.getOrNull(index - 1)?.recordedStopOrNull() != null
                        val connectsBelow = visibleRows.getOrNull(index + 1)?.recordedStopOrNull() != null
                        TimelineStopRow(
                            stop = row.stop,
                            connectsAbove = connectsAbove && row.stop.stopIndex > 0,
                            connectsBelow = connectsBelow && row.stop.stopIndex > 0,
                        )
                    }
                    TimelineRow.UnrecordedHeader -> Text(
                        text = stringResource(R.string.timeline_unrecorded_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }
            }
            if (visibleRows.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.timeline_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineSummaryCard(data: SessionTimelineData, locale: Locale) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.timeline_summary_delivered,
                    data.deliveredPackages,
                    data.totalPackages,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            val parts = mutableListOf<String>()
            data.spanMinutes?.let { parts += formatDurationMinutes(it) }
            data.totalKm?.let { parts += formatTimelineDistance(it, locale) }
            data.longestPauseMinutes?.let {
                parts += "${stringResource(R.string.timeline_longest_pause)} ${formatDurationMinutes(it)}"
            }
            if (parts.isNotEmpty()) {
                Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.timeline_recorded, data.recordedStops, data.totalStops),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IncomingTimelineNode(row: TimelineRow.IncomingNode) {
    val summary = row.incoming
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CourierSpacing.lg, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.timeline_incoming, row.order + 1),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.timeline_incoming_sub,
                        summary.deliveredPackages,
                        summary.totalPackages,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = formatTimelineTime(summary.incoming.time),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TimelineStopRow(
    stop: TimelineStopData,
    connectsAbove: Boolean = false,
    connectsBelow: Boolean = false,
) {
    val delivery = stop.item.delivery
    val statusAt = delivery.statusAt
    val scheme = MaterialTheme.colorScheme
    val dotColor = when (delivery.status) {
        SessionRepository.STATUS_DELIVERED -> scheme.tertiary
        SessionRepository.STATUS_RETURNED -> scheme.error
        SessionRepository.STATUS_RESCHEDULED -> scheme.secondary
        else -> scheme.outline
    }
    var legHeightPx by remember(stop) { mutableIntStateOf(0) }
    Box(modifier = Modifier.fillMaxWidth()) {
        if (connectsAbove || connectsBelow) {
            val spineColor = scheme.outlineVariant
            Canvas(modifier = Modifier.matchParentSize()) {
                val x = 54.dp.toPx() // 44dp time column + half of the 20dp dot gutter
                val dotCenterY = legHeightPx + 16.dp.toPx() // leg label + dot top padding/radius
                drawLine(
                    color = spineColor,
                    start = Offset(x, if (connectsAbove) 0f else dotCenterY),
                    end = Offset(x, if (connectsBelow) size.height else dotCenterY),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (stop.legMinutes != null || stop.legKm != null) {
            TimelineLegLabel(stop = stop) { legHeightPx = it }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = statusAt?.let { formatTimelineTime(it) } ?: "—",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .width(44.dp)
                    .padding(top = 14.dp),
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(44.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
            CourierCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CourierSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (PlaceholderCustomer.isPlaceholder(delivery.customerId)) {
                                stringResource(R.string.timeline_unassigned)
                            } else {
                                stop.item.customerName
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (stop.stopIndex > 0) {
                            Text(
                                text = stringResource(R.string.timeline_stop_number, stop.stopIndex),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (stop.item.customerAddress.isNotBlank() &&
                        !PlaceholderCustomer.isPlaceholder(delivery.customerId)
                    ) {
                        Text(
                            text = stop.item.customerAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DeliveryStatusPill(status = delivery.status)
                        Text(
                            text = pluralStringResource(
                                R.plurals.session_delivery_packages,
                                delivery.packages.toIntOrNull() ?: 0,
                                delivery.packages.toIntOrNull() ?: 0,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (statusAt == null) {
                            Text(
                                text = stringResource(R.string.timeline_no_time),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TimelineLegLabel(
    stop: TimelineStopData,
    onHeightChanged: ((Int) -> Unit)? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val distanceText = stop.legKm?.let { formatTimelineDistance(it, locale) }
    val primaryText = when {
        stop.legMinutes != null && distanceText != null ->
            "${stringResource(R.string.timeline_leg_min, stop.legMinutes)} · $distanceText"
        stop.legMinutes != null ->
            stringResource(R.string.timeline_leg_min, stop.legMinutes)
        distanceText != null -> distanceText
        else -> return
    }
    val scheme = MaterialTheme.colorScheme
    var rendered = 0
    Row(
        modifier = Modifier
            .onSizeChanged { onHeightChanged?.invoke(it.height) }
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(44.dp))
        Box(
            modifier = Modifier.width(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            if (rendered < 3 && stop.isLateRecord) {
                TimelineMarkPill(
                    text = stringResource(R.string.timeline_late_record),
                    containerColor = scheme.errorContainer,
                    contentColor = scheme.onErrorContainer,
                )
                rendered++
            }
            if (rendered < 3 && stop.isNoLocation) {
                TimelineMarkPill(
                    text = stringResource(R.string.timeline_no_location),
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                )
                rendered++
            }
            if (rendered < 3 && stop.isLongestPause && !stop.isLateRecord && stop.legMinutes != null) {
                TimelineMarkPill(
                    text = stringResource(
                        R.string.timeline_longest_pause_time,
                        formatDurationMinutes(stop.legMinutes),
                    ),
                    containerColor = scheme.tertiaryContainer,
                    contentColor = scheme.onTertiaryContainer,
                )
                rendered++
            }
            if (rendered < 3 && stop.isSameCustomer) {
                TimelineMarkPill(
                    text = stringResource(R.string.timeline_same_customer),
                    containerColor = scheme.surfaceVariant,
                    contentColor = scheme.onSurfaceVariant,
                )
                rendered++
            }
            if (rendered < 3 && stop.isLongJump && stop.legKm != null) {
                TimelineMarkPill(
                    text = stringResource(R.string.timeline_long_jump, stop.legKm),
                    containerColor = scheme.surfaceVariant,
                    contentColor = scheme.onSurfaceVariant,
                )
                rendered++
            }
        }
    }
}

@Composable
private fun TimelineMarkPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

