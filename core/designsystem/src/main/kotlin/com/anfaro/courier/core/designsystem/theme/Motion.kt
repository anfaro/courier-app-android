package com.anfaro.courier.core.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Shared motion tokens for fluid, spring-led transitions across the app.
 */
object CourierMotion {
    /** Shared duration tokens so shell/sessions transitions stay in sync. */
    const val DurationShort = 180
    const val DurationMedium = 280
    const val DurationLong = 360

    /** Quick fade used for predictive-back completion handoffs. */
    fun crossfadeSpec(): androidx.compose.animation.core.TweenSpec<Float> =
        androidx.compose.animation.core.tween(if (reducedMotion) 0 else DurationShort)

    /**
     * Set from CourierTheme when the system "remove animations" setting
     * is on (animator duration scale 0): shared springs collapse to
     * near-instant and crossfades become cuts.
     */
    @Volatile
    var reducedMotion: Boolean = false

    private fun <T> instant(): SpringSpec<T> = spring(
        dampingRatio = 1f,
        stiffness = 10000f,
    )

    /** Emphasized spring for hero/shell transitions. */
    fun <T> emphasized(): SpringSpec<T> = if (reducedMotion) instant() else spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Standard spring for everyday state changes. */
    fun <T> standard(): SpringSpec<T> = if (reducedMotion) instant() else spring(
        dampingRatio = 0.92f,
        stiffness = Spring.StiffnessMedium,
    )

    /** Snappy spring for small controls (icons, chips). */
    fun <T> snappy(): SpringSpec<T> = if (reducedMotion) instant() else spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessHigh,
    )

    /** Fade + gentle rise used for staggered list entrances. */
    fun enterDurationMillis(): Int = 420

    fun enterEasing() = FastOutSlowInEasing
}

/**
 * Plays a one-shot fade + rise + slight scale entrance when this element
 * first composes, delayed by [index] (capped) for a cascading stagger.
 * Pair with keyed lazy items so each item animates once per identity.
 */
@Composable
fun Modifier.staggeredEnter(index: Int = 0, maxDelayMillis: Int = 260): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = CourierMotion.enterDurationMillis(),
                delayMillis = (index * 45).coerceAtMost(maxDelayMillis),
                easing = CourierMotion.enterEasing(),
            ),
        )
    }
    val value = progress.value
    return graphicsLayer {
        alpha = value
        translationY = (1f - value) * 36f
        val scale = 0.96f + 0.04f * value
        scaleX = scale
        scaleY = scale
    }
}
