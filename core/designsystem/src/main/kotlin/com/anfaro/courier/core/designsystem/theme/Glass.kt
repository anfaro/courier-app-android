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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Translucent "glass" fill for bars and surfaces, meant to sit over
 * [CourierBackground] so the gradient mesh tints through. Uses the active
 * theme's card color, boosted to at least the requested alpha (the web
 * MD3 card is rgba white 12% + backdrop blur; we compensate for the lack
 * of real backdrop blur by raising opacity).
 */
@Composable
fun glassSurfaceColor(alpha: Float = 0.62f): Color {
    val tokens = LocalCourierTokens.current
    val baseAlpha = maxOf(alpha, tokens.cardBg.alpha)
    return tokens.cardBg.copy(alpha = baseAlpha)
}

/** Hairline border used on glass surfaces (from the active theme tokens). */
@Composable
fun glassBorderColor(): Color = LocalCourierTokens.current.cardBorder

/**
 * App backdrop mirroring the web BackgroundBlobs component: vivid radial
 * gradient base + four floating color blobs + neutral contrast scrim.
 * Blobs/gradient are hidden in Clay/Neu modes, matching the web CSS.
 */
@Composable
fun CourierBackground(modifier: Modifier = Modifier) {
    val tokens = LocalCourierTokens.current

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
    val driftX = (sin(phase.toDouble()) * 18.0).dp
    val driftY = (sin(phase.toDouble() * 1.7) * 14.0).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(tokens.backgroundSolid),
    ) {
        if (tokens.showBlobs && tokens.blobs.size >= 4) {
            // Vivid gradient base (web --backdrop-grad approximation).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tokens.blobs[0].copy(alpha = tokens.blobs[0].alpha * 0.7f),
                                Color.Transparent,
                            ),
                            center = androidx.compose.ui.geometry.Offset(60f, 0f),
                            radius = 900f,
                        ),
                    ),
            )
            Blob(
                color = tokens.blobs[0],
                sizeDp = 320.dp,
                alignment = Alignment.TopStart,
                offsetX = (-64).dp + driftX,
                offsetY = (-96).dp + driftY,
            )
            Blob(
                color = tokens.blobs[1],
                sizeDp = 352.dp,
                alignment = Alignment.TopEnd,
                offsetX = 96.dp - driftX,
                offsetY = 210.dp - driftY,
            )
            Blob(
                color = tokens.blobs[2],
                sizeDp = 320.dp,
                alignment = Alignment.BottomStart,
                offsetX = 90.dp + driftY,
                offsetY = (-10).dp - driftX,
            )
            Blob(
                color = tokens.blobs[3],
                sizeDp = 256.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 130.dp - driftY,
                offsetY = (-160).dp + driftX,
            )
            // Neutral contrast scrim keeps text readable over the backdrop.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.scrim),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Blob(
    color: Color,
    sizeDp: androidx.compose.ui.unit.Dp,
    alignment: Alignment,
    offsetX: androidx.compose.ui.unit.Dp,
    offsetY: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .align(alignment)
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
