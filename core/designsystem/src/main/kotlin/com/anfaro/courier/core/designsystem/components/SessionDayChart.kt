package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.designsystem.theme.CourierMotion

data class SessionDayPoint(
    val label: String,
    val total: Int,
    val delivered: Int,
)

/**
 * Daily volume for the selected period: one stacked bar per day — the
 * translucent total bar with the delivered portion filled at the
 * bottom — so a day's completion reads as a single proportion instead
 * of comparing twin bars. Columns fit the card width (scrolling only
 * when there are many days), so the last day is never clipped.
 * Zero days render as a small tick on the axis.
 */
@Composable
fun SessionDayChart(
    points: List<SessionDayPoint>,
    deliveredLabel: String,
    totalLabel: String,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val deliveredAll = points.sumOf { it.delivered }
    val totalAll = points.sumOf { it.total }
    val overallPct = if (totalAll > 0) (deliveredAll * 100f / totalAll).toInt() else 0
    val overallColor = when {
        overallPct >= 80 -> scheme.tertiary
        overallPct >= 50 -> scheme.secondary
        else -> scheme.error
    }
    val maxValue = points.maxOfOrNull { it.total } ?: 0
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    DayChartLegend(
                        color = scheme.tertiary,
                        label = deliveredLabel,
                        value = deliveredAll.toString(),
                        valueColor = scheme.onSurface,
                    )
                    DayChartLegend(
                        color = scheme.primary.copy(alpha = 0.45f),
                        label = totalLabel,
                        value = totalAll.toString(),
                        valueColor = scheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = deliveredLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$overallPct%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = overallColor,
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val spacing = 8.dp
                val fitted = (maxWidth - spacing * (points.size - 1).coerceAtLeast(0)) / points.size
                val columnWidth = maxOf(fitted, 24.dp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    points.forEachIndexed { index, point ->
                        val selected = selectedIndex == index
                        val dimmed = selectedIndex != null && !selected
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(columnWidth)
                                .clickable {
                                    selectedIndex = if (selected) null else index
                                },
                        ) {
                            DayChartStackedBar(
                                point = point,
                                maxValue = maxValue,
                                dimmed = dimmed,
                                label = "day-$index",
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = point.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            val selected = selectedIndex?.let { points.getOrNull(it) }
            if (selected != null) {
                Text(
                    text = "${selected.label} · $totalLabel ${selected.total} · $deliveredLabel ${selected.delivered}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DayChartLegend(color: Color, label: String, value: String, valueColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun DayChartStackedBar(
    point: SessionDayPoint,
    maxValue: Int,
    dimmed: Boolean,
    label: String,
) {
    val scheme = MaterialTheme.colorScheme
    val totalFraction = if (maxValue > 0) point.total.toFloat() / maxValue else 0f
    val deliveredFraction = if (maxValue > 0) point.delivered.toFloat() / maxValue else 0f
    val animatedTotal by animateFloatAsState(
        targetValue = totalFraction,
        animationSpec = CourierMotion.snappy<Float>(),
        label = "day-total-$label",
    )
    val animatedDelivered by animateFloatAsState(
        targetValue = deliveredFraction,
        animationSpec = CourierMotion.snappy<Float>(),
        label = "day-delivered-$label",
    )
    val chartHeight = 150f
    Box(
        modifier = Modifier.height(150.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (point.total <= 0) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(scheme.surfaceContainerHighest)
                    .alpha(if (dimmed) 0.45f else 1f),
            )
        } else {
            val totalHeight = (animatedTotal * chartHeight).dp.coerceAtLeast(6.dp)
            val deliveredHeight = (animatedDelivered * chartHeight).dp
                .coerceAtLeast(if (point.delivered > 0) 6.dp else 0.dp)
                .coerceAtMost(totalHeight)
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(totalHeight)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(scheme.primary.copy(alpha = 0.35f))
                    .alpha(if (dimmed) 0.45f else 1f),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(20.dp)
                        .height(deliveredHeight)
                        .background(scheme.tertiary),
                )
            }
        }
    }
}
