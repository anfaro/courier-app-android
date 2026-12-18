package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
 * Port of the web SessionDayChart (components/SessionDayChart.tsx):
 * grouped vertical Total/Delivered bars per day, legend header with
 * overall delivered %, horizontal scrolling, tap a day to inspect it.
 * Colors use Material You roles (Total = primary, Delivered = tertiary).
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
    val maxValue = points.maxOfOrNull { maxOf(it.total, it.delivered) } ?: 0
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
                        value = deliveredAll.toString(),
                        valueColor = scheme.onSurface,
                    )
                    DayChartLegend(
                        color = scheme.primary,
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEachIndexed { index, point ->
                    val selected = selectedIndex == index
                    val dimmed = selectedIndex != null && !selected
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(36.dp)
                            .clickable {
                                selectedIndex = if (selected) null else index
                            },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DayChartBar(
                                color = scheme.primary,
                                value = point.total,
                                maxValue = maxValue,
                                dimmed = dimmed,
                                label = "day-total-$index",
                            )
                            DayChartBar(
                                color = scheme.tertiary,
                                value = point.delivered,
                                maxValue = maxValue,
                                dimmed = dimmed,
                                label = "day-delivered-$index",
                            )
                        }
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
private fun DayChartLegend(color: Color, value: String, valueColor: Color) {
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
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun DayChartBar(
    color: Color,
    value: Int,
    maxValue: Int,
    dimmed: Boolean,
    label: String,
) {
    val fraction = if (maxValue > 0) value.toFloat() / maxValue.toFloat() else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = CourierMotion.snappy<Float>(),
        label = label,
    )
    Box(
        modifier = Modifier
            .width(16.dp)
            .height(if (value > 0) (animatedFraction * 150f).dp.coerceAtLeast(6.dp) else 4.dp)
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(color)
            .alpha(if (dimmed) 0.45f else 1f),
    )
}
