package com.anfaro.courier.feature.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.StatusBarSegment
import com.anfaro.courier.core.designsystem.components.StatusLegendRow
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.components.StatusStackedBar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDeliveryHistoryScreen(
    state: CustomerDeliveryHistoryUiState,
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onPresetChange: (DeliveryHistoryPreset) -> Unit,
    onCustomRange: (LocalDate, LocalDate) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val historyReveal = rememberPagedReveal(
        resetKey = listOf(state.preset, state.customStart, state.customEnd),
        pageSize = 15,
    )
    val locale = LocalConfiguration.current.locales[0]
    var showRangePicker by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_customer_close),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.customer_detail_delivery_history),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                state.customer?.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.preset == DeliveryHistoryPreset.ALL,
                onClick = { onPresetChange(DeliveryHistoryPreset.ALL) },
                label = { Text(stringResource(R.string.delivery_history_preset_all)) },
            )
            FilterChip(
                selected = state.preset == DeliveryHistoryPreset.THIS_MONTH,
                onClick = { onPresetChange(DeliveryHistoryPreset.THIS_MONTH) },
                label = { Text(stringResource(R.string.delivery_history_preset_month)) },
            )
            FilterChip(
                selected = state.preset == DeliveryHistoryPreset.LAST_30_DAYS,
                onClick = { onPresetChange(DeliveryHistoryPreset.LAST_30_DAYS) },
                label = { Text(stringResource(R.string.delivery_history_preset_days30)) },
            )
            FilterChip(
                selected = state.preset == DeliveryHistoryPreset.CUSTOM,
                onClick = { showRangePicker = true },
                label = { Text(stringResource(R.string.delivery_history_custom)) },
            )
        }

        if (state.preset == DeliveryHistoryPreset.CUSTOM && state.customStart != null && state.customEnd != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatHistoryDateLabel(state.customStart, locale)} – ${formatHistoryDateLabel(state.customEnd, locale)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearFilter) {
                    Text(stringResource(R.string.customer_history_clear_filter))
                }
            }
        }

        if (state.entries.isNotEmpty()) {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatusStackedBar(
                        segments = listOf(
                            StatusBarSegment(scheme.tertiary, state.fraction(state.delivered)),
                            StatusBarSegment(scheme.error, state.fraction(state.returned)),
                            StatusBarSegment(scheme.secondary, state.fraction(state.rescheduled)),
                            StatusBarSegment(scheme.surfaceVariant, state.fraction(state.pending)),
                        ),
                        height = 14.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusLegendRow(
                            color = scheme.tertiary,
                            label = stringResource(R.string.delivery_status_delivered),
                            count = state.delivered,
                            percent = percentOf(state.delivered, state.total),
                        )
                        StatusLegendRow(
                            color = scheme.error,
                            label = stringResource(R.string.delivery_status_returned),
                            count = state.returned,
                            percent = percentOf(state.returned, state.total),
                        )
                        StatusLegendRow(
                            color = scheme.secondary,
                            label = stringResource(R.string.delivery_status_rescheduled),
                            count = state.rescheduled,
                            percent = percentOf(state.rescheduled, state.total),
                        )
                        StatusLegendRow(
                            color = scheme.surfaceVariant,
                            label = stringResource(R.string.delivery_status_pending),
                            count = state.pending,
                            percent = percentOf(state.pending, state.total),
                        )
                    }
                }
            }
        }

        if (state.entries.isEmpty()) {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyState(
                        title = if (state.preset == DeliveryHistoryPreset.ALL) {
                            stringResource(R.string.customer_detail_no_delivery_data)
                        } else {
                            stringResource(R.string.customer_history_empty_range)
                        },
                        body = "",
                    )
                    if (state.preset != DeliveryHistoryPreset.ALL) {
                        TextButton(onClick = onClearFilter) {
                            Text(stringResource(R.string.customer_history_clear_filter))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val grouped = state.entries.groupBy { it.date }
                for ((date, dayEntries) in grouped.entries.take(historyReveal.visibleCount)) {
                    item(key = "date-$date") {
                        Text(
                            text = formatHistoryDateLabel(
                                runCatching { LocalDate.parse(date) }.getOrNull() ?: return@item,
                                locale,
                            ).uppercase(locale),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    items(dayEntries, key = { it.deliveryId }) { entry ->
                        DeliveryHistoryRow(
                            entry = entry,
                            locale = locale,
                            onClick = { onOpenSession(entry.sessionId) },
                        )
                    }
                }
                if (historyReveal.visibleCount < grouped.size) {
                    item {
                        PagedLoadMoreFooter(hasMore = true, onLoadMore = historyReveal::loadMore)
                    }
                }
            }
        }
    }

    if (showRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = state.customStart?.let {
                it.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
            initialSelectedEndDateMillis = state.customEnd?.let {
                it.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        )
        AlertDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val start = rangeState.selectedStartDateMillis
                        val end = rangeState.selectedEndDateMillis
                        if (start != null && end != null) {
                            onCustomRange(
                                Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).toLocalDate(),
                                Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate(),
                            )
                        }
                        showRangePicker = false
                    },
                    enabled = rangeState.selectedStartDateMillis != null &&
                        rangeState.selectedEndDateMillis != null,
                ) {
                    Text(stringResource(R.string.customer_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text(stringResource(R.string.customer_cancel))
                }
            },
            text = {
                DateRangePicker(state = rangeState)
            },
        )
    }
}

private fun percentOf(count: Int, total: Int): Int =
    if (total > 0) (count * 100f / total).toInt() else 0

private fun formatHistoryDateLabel(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale))

@Composable
private fun DeliveryHistoryRow(
    entry: DeliveryHistoryEntry,
    locale: Locale,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (entry.status) {
        SessionRepository.STATUS_DELIVERED ->
            scheme.tertiaryContainer to scheme.onTertiaryContainer
        SessionRepository.STATUS_RETURNED ->
            scheme.errorContainer to scheme.onErrorContainer
        SessionRepository.STATUS_RESCHEDULED ->
            scheme.secondaryContainer to scheme.onSecondaryContainer
        else ->
            scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(R.plurals.customer_history_packages, entry.packages, entry.packages),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                entry.incomingTimeMillis?.let { millis ->
                    Text(
                        text = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("HH:mm", locale)),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            StatusPill(
                text = stringResource(statusLabelRes(entry.status)),
                containerColor = container,
                contentColor = content,
            )
        }
    }
}

private fun statusLabelRes(status: String): Int = when (status) {
    SessionRepository.STATUS_DELIVERED -> R.string.delivery_status_delivered
    SessionRepository.STATUS_RETURNED -> R.string.delivery_status_returned
    SessionRepository.STATUS_RESCHEDULED -> R.string.delivery_status_rescheduled
    else -> R.string.delivery_status_pending
}
