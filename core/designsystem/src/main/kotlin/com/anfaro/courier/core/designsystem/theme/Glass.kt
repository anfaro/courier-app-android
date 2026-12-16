package com.anfaro.courier.core.designsystem.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** True when the current scheme is dark (derived from background luminance). */
@Composable
private fun isDarkScheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Translucent "glass" fill for bars and surfaces, meant to sit over
 * [CourierBackground] so the gradient mesh tints through.
 */
@Composable
fun glassSurfaceColor(alpha: Float = 0.62f): Color {
    val dark = isDarkScheme()
    return if (dark) {
        Color(0xFF111827).copy(alpha = alpha)
    } else {
        Color.White.copy(alpha = alpha)
    }
}

/** Hairline light border used on glass surfaces. */
@Composable
fun glassBorderColor(): Color {
    val dark = isDarkScheme()
    return if (dark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }
}

/**
 * App backdrop: a soft vertical gradient topped with slowly drifting,
 * heavily diffused color blobs (primary/indigo/cyan). Glass surfaces drawn
 * on top pick up these hues for the frosted-glass look.
 */
@Composable
fun CourierBackground(modifier: Modifier = Modifier) {
    val dark = isDarkScheme()
    val background = MaterialTheme.colorScheme.background
    val baseBrush = if (dark) {
        Brush.verticalGradient(
            listOf(
                background,
                Color(0xFF0F1B33),
                Color(0xFF0B1220),
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFEAF1FF),
                background,
                Color(0xFFF1F5FF),
            ),
        )
    }

    val transition = rememberInfiniteTransition(label = "courier-background")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blob-phase",
    )
    val driftX = (sin(phase.toDouble()) * 26.0).dp
    val driftY = (sin(phase.toDouble() * 1.7) * 20.0).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(baseBrush),
    ) {
        Blob(
            color = BrandBlue.copy(alpha = if (dark) 0.34f else 0.28f),
            sizeDp = 420.dp,
            offsetX = (-120).dp + driftX,
            offsetY = (-140).dp + driftY,
        )
        Blob(
            color = BrandCyan.copy(alpha = if (dark) 0.26f else 0.24f),
            sizeDp = 360.dp,
            offsetX = 230.dp - driftX,
            offsetY = (-60).dp - driftY,
        )
        Blob(
            color = BrandIndigo.copy(alpha = if (dark) 0.30f else 0.20f),
            sizeDp = 460.dp,
            offsetX = 180.dp + driftY,
            offsetY = 520.dp - driftX,
        )
        Blob(
            color = BrandBlue.copy(alpha = if (dark) 0.22f else 0.16f),
            sizeDp = 300.dp,
            offsetX = (-90).dp - driftY,
            offsetY = 560.dp + driftX,
        )
    }
}

@Composable
private fun Blob(
    color: Color,
    sizeDp: Dp,
    offsetX: Dp,
    offsetY: Dp,
) {
    Box(
        modifier = Modifier
            .offset(x = offsetX, y = offsetY)
            .size(sizeDp)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                ),
                shape = CircleShape,
            ),
    )
}
