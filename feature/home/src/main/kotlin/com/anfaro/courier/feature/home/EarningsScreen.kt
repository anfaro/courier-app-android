package com.anfaro.courier.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EarningsRoute(
    modifier: Modifier = Modifier,
    viewModel: EarningsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    EarningsScreen(
        state = state,
        modifier = modifier,
        onPrevious = viewModel::previousPeriod,
        onNext = viewModel::nextPeriod,
    )
}

@Composable
fun EarningsScreen(
    state: EarningsUiState,
    modifier: Modifier = Modifier,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(modifier = Modifier.staggeredEnter(0)) {
                Text(
                    text = stringResource(R.string.earnings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = stringResource(
                        R.string.earnings_per_package_rate,
                        formatRupiahCompact(state.ratePerPackage.toLong(), locale),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            EarningsHeroCard(
                state = state,
                locale = locale,
                onPrevious = onPrevious,
                onNext = onNext,
                modifier = Modifier.staggeredEnter(1),
            )
        }

        if (state.dailyBreakdown.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEnter(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EarningsStatCard(
                        label = stringResource(R.string.earnings_best_day),
                        value = formatRupiahCompact(state.bestDay?.earnings ?: 0L, locale),
                        sub = state.bestDay?.let { formatDateShort(it.date, locale) } ?: "-",
                        modifier = Modifier.weight(1f),
                    )
                    EarningsStatCard(
                        label = stringResource(R.string.earnings_daily_average),
                        value = formatRupiahCompact(state.dailyAverage, locale),
                        sub = "${state.dailyBreakdown.size} ${stringResource(R.string.earnings_days)}",
                        modifier = Modifier.weight(1f),
                    )
                    EarningsStatCard(
                        label = stringResource(R.string.earnings_total_sessions),
                        value = state.dailyBreakdown.size.toString(),
                        sub = "${state.totalDelivered} ${stringResource(R.string.home_packages_delivered)}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(3)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SectionHeader(title = stringResource(R.string.earnings_amount))
                        state.dailyBreakdown.forEachIndexed { index, day ->
                            EarningsBarRow(day = day, max = state.maxEarnings, locale = locale, index = index)
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.staggeredEnter(4),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(title = stringResource(R.string.earnings_per_day))
                    state.dailyBreakdown.forEach { day ->
                        CourierCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = formatDateFull(day.date, locale),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.earnings_total_delivered, day.delivered),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = formatRupiah(day.earnings, locale),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(2)) {
                    EmptyState(
                        title = stringResource(R.string.earnings_no_sessions),
                        body = "",
                    )
                }
            }
        }
    }
}

@Composable
private fun EarningsHeroCard(
    state: EarningsUiState,
    locale: Locale,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                ),
            )
            .padding(24.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(144.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.earnings_current_period).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.15f),
                        contentColor = Color.White,
                    ) {
                        IconButton(onClick = onPrevious, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.earnings_period_prev),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (state.isCurrentPeriod) 0.08f else 0.15f),
                        contentColor = Color.White,
                    ) {
                        IconButton(
                            onClick = onNext,
                            enabled = !state.isCurrentPeriod,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.earnings_period_next),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Text(
                text = formatRupiah(state.totalEarnings, locale),
                style = MaterialTheme.typography.headlineMedium,
                fontSize = androidx.compose.ui.unit.TextUnit(38f, androidx.compose.ui.unit.TextUnitType.Sp),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
                text = stringResource(R.string.earnings_total_delivered, state.totalDelivered),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
            )
            Text(
                text = stringResource(
                    R.string.earnings_next_cutoff,
                    formatDateShort(state.periodEnd, locale),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun EarningsStatCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    CourierCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EarningsBarRow(
    day: EarningsDay,
    max: Long,
    locale: Locale,
    index: Int,
) {
    val fraction = if (max > 0) day.earnings.toFloat() / max.toFloat() else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 500, delayMillis = (index.coerceAtMost(10) * 20)),
        label = "earnings-bar-${day.date}",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = formatDateShort(day.date, locale),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedFraction.coerceIn(0f, 1f))
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary),
                        ),
                    ),
            )
        }
        Text(
            text = formatRupiahCompact(day.earnings, locale),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(76.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

private fun formatRupiah(amount: Long, locale: Locale): String =
    "Rp " + String.format(Locale("in", "ID"), "%,d", amount)

private fun formatRupiahCompact(amount: Long, locale: Locale): String = when {
    amount >= 1_000_000 -> String.format(Locale.US, "Rp%.1fjt", amount / 1_000_000.0)
    amount >= 1_000 -> String.format(Locale.US, "Rp%.0frb", amount / 1_000.0)
    else -> "Rp$amount"
}

private fun formatDateFull(date: String, locale: Locale): String =
    runCatching {
        LocalDate.parse(date.take(10)).format(
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale),
        )
    }.getOrDefault(date)

private fun formatDateShort(date: String, locale: Locale): String =
    runCatching {
        LocalDate.parse(date.take(10)).format(
            DateTimeFormatter.ofPattern("EEE, dd MMM", locale),
        )
    }.getOrDefault(date)
