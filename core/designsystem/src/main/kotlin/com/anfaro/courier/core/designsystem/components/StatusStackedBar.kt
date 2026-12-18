package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.designsystem.theme.CourierMotion

data class StatusBarSegment(
    val color: Color,
    /** Fraction of the total width, 0f..1f. */
    val fraction: Float,
)

/**
 * Material You stacked status bar: rounded segments whose widths animate
 * (spring) to their fractions. Falls back to a track color when segments
 * sum to less than 1 (e.g. pending remainder).
 */
@Composable
fun StatusStackedBar(
    segments: List<StatusBarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        segments.forEach { segment ->
            val animatedFraction by animateFloatAsState(
                targetValue = segment.fraction.coerceIn(0f, 1f),
                animationSpec = CourierMotion.snappy<Float>(),
                label = "status-bar-segment",
            )
            if (animatedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(animatedFraction)
                        .background(segment.color),
                )
            }
        }
    }
}

/** Legend row for a status segment: color dot, label, count, and percent. */
@Composable
fun StatusLegendRow(
    color: Color,
    label: String,
    count: Int,
    percent: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
            textAlign = TextAlign.End,
        )
    }
}

data class StatusColumnSegment(
    val color: Color,
    val label: String,
    val value: Int,
)

/**
 * Vertical bar chart: one animated column per segment, height proportional
 * to its value relative to the maximum, count label above, status label
 * below a hairline baseline.
 */
@Composable
fun StatusColumnChart(
    segments: List<StatusColumnSegment>,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 72.dp,
) {
    val maxValue = segments.maxOfOrNull { it.value } ?: 0
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            segments.forEach { segment ->
                val fraction = if (maxValue > 0) {
                    segment.value.toFloat() / maxValue.toFloat()
                } else {
                    0f
                }
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = CourierMotion.snappy<Float>(),
                    label = "status-column-${segment.label}",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = segment.value.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(
                                if (segment.value > 0) {
                                    (animatedFraction * maxHeight.value).dp.coerceAtLeast(8.dp)
                                } else {
                                    4.dp
                                },
                            )
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(segment.color),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            segments.forEach { segment ->
                Text(
                    text = segment.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(76.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
