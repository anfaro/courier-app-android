package com.anfaro.courier.feature.home.salary

import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.data.salary.SalaryPeriod
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.CourierDatePickerDialog
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.SectionHeader
import androidx.compose.material3.ModalBottomSheet
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.feature.home.R
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToInt

private fun formatRupiah(amount: Long, locale: Locale): String {
    val grouped = NumberFormat.getNumberInstance(locale).format(amount)
    return "Rp$grouped"
}

private fun formatSigned(amount: Long, locale: Locale): String =
    if (amount >= 0) "+${formatRupiah(amount, locale)}" else "−${formatRupiah(-amount, locale)}"

private fun formatPeriodDate(dateStr: String, locale: Locale): String {
    val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return dateStr
    val pattern = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    return date.format(pattern)
}

@Composable
private fun SalaryStatusPill(status: SalaryPeriodStatus) {
    val (container, content, labelRes) = when (status) {
        SalaryPeriodStatus.RECEIVED -> Triple(
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.onTertiary,
            R.string.salary_status_received,
        )
        SalaryPeriodStatus.AWAITING_TRANSFER -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            R.string.salary_status_awaiting,
        )
        SalaryPeriodStatus.UPCOMING -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            R.string.salary_status_upcoming,
        )
        SalaryPeriodStatus.ONGOING -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            R.string.salary_status_ongoing,
        )
    }
    StatusPill(text = stringResource(labelRes), containerColor = container, contentColor = content)
}

@Composable
fun SalaryOverviewRoute(
    modifier: Modifier = Modifier,
    viewModel: SalaryViewModel = hiltViewModel(),
    onOpenBreakdown: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    var showTransfer by remember { mutableStateOf(false) }
    val latestSettled = state.history.firstOrNull {
        it.status == SalaryPeriodStatus.AWAITING_TRANSFER || it.status == SalaryPeriodStatus.RECEIVED
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.salary_expected_current),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatRupiah(state.expected, locale),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        SalaryStatusPill(state.status)
                    }
                    Text(
                        text = stringResource(
                            R.string.salary_period_packages,
                            state.deliveredPackages,
                            formatRupiah(state.ratePerPackage.toLong(), locale),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.salary_pay_date,
                            formatPeriodDate(state.selectedPeriod.payDate, locale),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.unpaidBalance > 0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.salary_unpaid,
                                        state.unpaidPeriods,
                                        formatRupiah(state.unpaidBalance, locale),
                                        state.unpaidPeriods,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (latestSettled != null) {
            item {
                CourierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.salary_latest_period),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            SalaryStatusPill(latestSettled.status)
                        }
                        Text(
                            text = "${formatPeriodDate(latestSettled.period.start, locale)} – " +
                                formatPeriodDate(latestSettled.period.end, locale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.salary_expected),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatRupiah(latestSettled.expected, locale),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.salary_received),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val receivedAmt = latestSettled.received
                                if (receivedAmt != null) {
                                    Text(
                                        text = formatRupiah(receivedAmt, locale),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.salary_not_received),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        val variance = latestSettled.variance
                        if (variance != null) {
                            Text(
                                text = stringResource(R.string.salary_variance) +
                                    " " + formatSigned(variance, locale),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (variance >= 0) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                        if (latestSettled.status == SalaryPeriodStatus.AWAITING_TRANSFER) {
                            Text(
                                text = stringResource(
                                    R.string.salary_expected_on,
                                    formatPeriodDate(latestSettled.period.payDate, locale),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { showTransfer = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.salary_record_transfer))
                            }
                        }
                    }
                }
            }
        }
        if (state.expensesTotal > 0 || state.adjustmentsNet != 0L) {
            item {
                CourierCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBreakdown() },
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.salary_expenses_adjustments_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        SalaryBreakdownLine(
                            label = stringResource(R.string.salary_expenses_total),
                            amount = -state.expensesTotal,
                            locale = locale,
                            signed = true,
                        )
                        SalaryBreakdownLine(
                            label = stringResource(R.string.salary_adjustments_net),
                            amount = state.adjustmentsNet,
                            locale = locale,
                            signed = true,
                        )
                    }
                }
            }
        }
        val recentReceived = state.history.filter {
            it.status == SalaryPeriodStatus.RECEIVED
        }.take(3)
        if (recentReceived.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.salary_recent_payouts))
            }
            items(recentReceived, key = { "recent-" + it.period.start }) { entry ->
                CourierCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.selectPeriod(entry.period)
                            onOpenBreakdown()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${formatPeriodDate(entry.period.start, locale)} - " +
                                    formatPeriodDate(entry.period.end, locale),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.salary_received),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = entry.received?.let { formatRupiah(it, locale) } ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
    }

    RecordTransferSheet(
            show = showTransfer && latestSettled != null,
            period = latestSettled?.period ?: state.selectedPeriod,
            onDismiss = { showTransfer = false },
            onSave = { amount, bonus, date, method, note, onResult ->
                latestSettled?.period?.let { viewModel.selectPeriod(it) }
                viewModel.recordTransfer(amount, bonus, date, method, note) { result ->
                    if (result.isSuccess) showTransfer = false
                    onResult(result)
                }
            },
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryBreakdownRoute(
    modifier: Modifier = Modifier,
    viewModel: SalaryViewModel = hiltViewModel(),
    onOpenSession: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    var showTransfer by remember { mutableStateOf(false) }
    var showExpense by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::previousPeriod,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        ),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.earnings_period_prev),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${formatPeriodDate(state.selectedPeriod.start, locale)} – " +
                                formatPeriodDate(state.selectedPeriod.end, locale),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(
                                R.string.salary_pay_date,
                                formatPeriodDate(state.selectedPeriod.payDate, locale),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = viewModel::nextPeriod,
                        enabled = !state.isCurrentPeriod,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        ),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.earnings_period_next),
                        )
                    }
                }
            }
        }

        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SalaryBreakdownLine(
                        label = stringResource(R.string.salary_gross, state.deliveredPackages),
                        amount = state.gross,
                        locale = locale,
                    )
                    if (state.adjustmentsNet != 0L) {
                        SalaryBreakdownLine(
                            label = stringResource(R.string.salary_adjustments_net),
                            amount = state.adjustmentsNet,
                            locale = locale,
                            signed = true,
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    SalaryBreakdownLine(
                        label = stringResource(R.string.salary_expected),
                        amount = state.expected,
                        locale = locale,
                        emphasized = true,
                    )
                    val receivedAmount = state.received
                    if (receivedAmount != null) {
                        SalaryBreakdownLine(
                            label = stringResource(R.string.salary_received),
                            amount = receivedAmount,
                            locale = locale,
                            emphasized = true,
                        )
                        state.variance?.let { variance ->
                            SalaryBreakdownLine(
                                label = stringResource(R.string.salary_variance),
                                amount = variance,
                                locale = locale,
                                signed = true,
                                color = if (variance >= 0) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                    }
                    if (state.expensesTotal != 0L) {
                        SalaryBreakdownLine(
                            label = stringResource(R.string.salary_expenses_total),
                            amount = -state.expensesTotal,
                            locale = locale,
                            signed = true,
                        )
                    }
                    if (state.status != SalaryPeriodStatus.RECEIVED &&
                        state.status == SalaryPeriodStatus.AWAITING_TRANSFER
                    ) {
                        Button(
                            onClick = { showTransfer = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.salary_record_transfer))
                        }
                    }
                }
            }
        }

        if (state.days.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.earnings_per_day))
            }
            item {
                val chartPoints = buildSalaryChartPoints(state.selectedPeriod, state.days)
                CourierCard(modifier = Modifier.fillMaxWidth()) {
                    SalaryPerDayChart(
                        points = chartPoints,
                        locale = locale,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    )
                }
            }
        }

        if (state.sessions.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.salary_sessions_title))
            }
            items(state.sessions, key = { "session-" + it.sessionId }) { row ->
                CourierCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(row.sessionId) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatPeriodDate(row.date, locale),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(
                                    R.string.salary_session_packages,
                                    row.delivered,
                                    row.totalPackages,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatRupiah(row.earnings, locale),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (state.adjustments.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.salary_adjustments_title))
            }
            items(state.adjustments, key = { "adj-" + it.id }) { adj ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(adj.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = adj.type.uppercase(locale),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = formatSigned(adj.signedAmount.toLong(), locale),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (adj.signedAmount >= 0) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader(
                    title = stringResource(R.string.salary_expenses_title),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    IconButton(onClick = { showExpense = true }) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.salary_add_expense),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        if (state.expenses.isEmpty()) {
            item {
                CourierCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyState(
                        title = stringResource(R.string.salary_no_expenses),
                        body = "",
                    )
                }
            }
        } else {
            items(state.expenses, key = { "exp-" + it.id }) { expense ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            expense.category,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formatPeriodDate(expense.date, locale) +
                                (expense.note?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = formatRupiah(expense.amount.toLong(), locale),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { viewModel.deleteExpense(expense.id) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.salary_delete_expense),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    RecordTransferSheet(
            show = showTransfer,
            period = state.selectedPeriod,
            onDismiss = { showTransfer = false },
            onSave = { amount, bonus, date, method, note, onResult ->
                viewModel.recordTransfer(amount, bonus, date, method, note) { result ->
                    if (result.isSuccess) showTransfer = false
                    onResult(result)
                }
            },
        )
    AddExpenseSheet(
            show = showExpense,
            onDismiss = { showExpense = false },
            onSave = { date, category, amount, note, onResult ->
                viewModel.addExpense(date, category, amount, note) { result ->
                    if (result.isSuccess) showExpense = false
                    onResult(result)
                }
            },
        )
}

@Composable
private fun SalaryBreakdownLine(
    label: String,
    amount: Long,
    locale: Locale,
    signed: Boolean = false,
    emphasized: Boolean = false,
    color: Color = Color.Unspecified,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
        )
        Text(
            text = if (signed) formatSigned(amount, locale) else formatRupiah(amount, locale),
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
        )
    }
}

@Composable
fun SalaryHistoryRoute(
    modifier: Modifier = Modifier,
    viewModel: SalaryViewModel = hiltViewModel(),
    onSelectPeriod: (SalaryPeriod) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            val totalPaid = state.history.filter {
                it.status == SalaryPeriodStatus.RECEIVED
            }.sumOf { it.received ?: 0L }
            val totalUnpaid = state.history.filter {
                it.status == SalaryPeriodStatus.AWAITING_TRANSFER && it.expected > 0
            }.sumOf { it.expected }
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.salary_received),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatRupiah(totalPaid, locale),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.salary_unpaid_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatRupiah(totalUnpaid, locale),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        items(state.history, key = { "period-" + it.period.start }) { entry ->
            CourierCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectPeriod(entry.period) },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${formatPeriodDate(entry.period.start, locale)} – " +
                                formatPeriodDate(entry.period.end, locale),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        SalaryStatusPill(entry.status)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.salary_expected) +
                                " " + formatRupiah(entry.expected, locale),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val receivedAmt = entry.received
                        if (receivedAmt != null) {
                            Text(
                                text = stringResource(R.string.salary_received) +
                                    " " + formatRupiah(receivedAmt, locale),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.salary_not_received),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val variance = entry.variance
                    if (variance != null) {
                        Text(
                            text = stringResource(R.string.salary_variance) +
                                " " + formatSigned(variance, locale),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (variance >= 0) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    } else {
                        Text(
                            text = stringResource(
                                R.string.salary_expected_on,
                                formatPeriodDate(entry.period.payDate, locale),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SalaryDateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { showPicker = true }, modifier = modifier) {
        Text(if (value.isBlank()) label else "$label: $value")
    }
    if (showPicker) {
        val initial = runCatching { LocalDate.parse(value) }.getOrNull() ?: LocalDate.now()
        CourierDatePickerDialog(
            title = label,
            initialDate = initial,
            confirmLabel = stringResource(android.R.string.ok),
            cancelLabel = stringResource(android.R.string.cancel),
            closeContentDescription = label,
            previousMonthDescription = stringResource(R.string.earnings_period_prev),
            nextMonthDescription = stringResource(R.string.earnings_period_next),
            todayLabel = stringResource(R.string.picker_today),
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                onValueChange(picked.toString())
                showPicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordTransferSheet(
    show: Boolean,
    period: SalaryPeriod,
    onDismiss: () -> Unit,
    onSave: (Int, Int, String, String?, String?, (Result<Unit>) -> Unit) -> Unit,
) {
    var busy by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        var salaryText by remember { mutableStateOf("") }
        var bonusText by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var method by remember { mutableStateOf<String?>(null) }
        var note by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.salary_record_transfer) +
                    " — ${period.start} → ${period.end}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = salaryText,
                onValueChange = { salaryText = it.filter { c -> c.isDigit() }; error = null },
                label = { Text(stringResource(R.string.salary_transfer_amount)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = bonusText,
                onValueChange = { bonusText = it.filter { c -> c.isDigit() }; error = null },
                label = { Text(stringResource(R.string.salary_transfer_bonus)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            SalaryDateField(
                label = stringResource(R.string.salary_transfer_date),
                value = date,
                onValueChange = { date = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("transfer", "ewallet", "cash").forEach { value ->
                    val labelRes = when (value) {
                        "transfer" -> R.string.salary_method_transfer
                        "ewallet" -> R.string.salary_method_ewallet
                        else -> R.string.salary_method_cash
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (method == value) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (method == value) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.clickable { method = value },
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.salary_note)) },
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (busy) return@Button
                    val amount = salaryText.toIntOrNull()
                    if (amount == null || amount < 0) {
                        error = "Invalid amount"
                        return@Button
                    }
                    busy = true
                    onSave(amount, bonusText.toIntOrNull() ?: 0, date, method, note.ifBlank { null }) { result ->
                        busy = false
                        result.onFailure { error = it.message }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.salary_save_transfer))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String?, (Result<Unit>) -> Unit) -> Unit,
) {
    var busy by remember { mutableStateOf(false) }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var category by remember { mutableStateOf("fuel") }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        val categories = listOf("fuel", "food", "parking", "other")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.salary_add_expense),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            SalaryDateField(
                label = stringResource(R.string.salary_transfer_date),
                value = date,
                onValueChange = { date = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { value ->
                    val labelRes = when (value) {
                        "fuel" -> R.string.salary_expense_fuel
                        "food" -> R.string.salary_expense_food
                        "parking" -> R.string.salary_expense_parking
                        else -> R.string.salary_expense_other
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (category == value) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (category == value) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.clickable { category = value },
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() }; error = null },
                label = { Text(stringResource(R.string.salary_expense_amount)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.salary_note)) },
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (busy) return@Button
                    val amount = amountText.toIntOrNull()
                    if (amount == null || amount <= 0) {
                        error = "Invalid amount"
                        return@Button
                    }
                    busy = true
                    onSave(date, category, amount, note.ifBlank { null }) { result ->
                        busy = false
                        result.onFailure { error = it.message }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.salary_add_expense))
            }
        }
    }
}

@Composable
private fun SalaryPerDayChart(
    points: List<SalaryChartPoint>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    var revealTarget by remember(points) { mutableStateOf(0f) }
    val reveal by animateFloatAsState(
        targetValue = revealTarget,
        animationSpec = CourierMotion.snappy<Float>(),
        label = "salary-chart-reveal",
    )
    LaunchedEffect(points) { revealTarget = 1f }
    val maxEarnings = points.maxOfOrNull { it.earnings } ?: 0L
    val axisFormatter = java.time.format.DateTimeFormatter.ofPattern("d MMM", locale)
    val chartDescription = stringResource(R.string.salary_chart_cd)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = chartDescription }
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val padL = 10.dp.toPx()
                            val padR = 10.dp.toPx()
                            val chartW = (size.width - padL - padR).coerceAtLeast(1f)
                            val perPoint = chartW / points.size.coerceAtLeast(1)
                            selectedIndex = (((offset.x - padL) / perPoint).toInt())
                                .coerceIn(0, points.lastIndex)
                        }
                    },
            ) {
                val padL = 10.dp.toPx()
                val padR = 10.dp.toPx()
                val padT = 14.dp.toPx()
                val padB = 10.dp.toPx()
                val chartW = (size.width - padL - padR).coerceAtLeast(1f)
                val chartH = (size.height - padT - padB).coerceAtLeast(1f)
                val maxV = maxEarnings.toFloat().coerceAtLeast(1f)
                // Discrete daily amounts: one bar per day (zero days are
                // baseline ticks), reveal scales bar heights.
                val slotW = chartW / points.size.coerceAtLeast(1)
                val barW = minOf(slotW * 0.62f, 26.dp.toPx())
                points.forEachIndexed { index, point ->
                    val isSelected = index == selectedIndex
                    val fraction = if (maxV > 0f) {
                        point.earnings.toFloat() / maxV
                    } else {
                        0f
                    }
                    val barH = (fraction * chartH * reveal.coerceIn(0f, 1f)).coerceAtLeast(
                        if (point.earnings > 0) 4.dp.toPx() else 3.dp.toPx(),
                    )
                    val x = padL + slotW * index + (slotW - barW) / 2f
                    val color = when {
                        point.earnings <= 0L -> scheme.outlineVariant
                        isSelected -> scheme.primary
                        else -> scheme.primary.copy(alpha = 0.55f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, padT + chartH - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = points.first().date.format(axisFormatter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].date.format(axisFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = points.last().date.format(axisFormatter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val selected = selectedIndex?.let { points.getOrNull(it) }
        if (selected != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${formatPeriodDate(selected.date.toString(), locale)} · " +
                    "${formatRupiah(selected.earnings, locale)} · " +
                    stringResource(R.string.salary_chart_delivered, selected.delivered),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
