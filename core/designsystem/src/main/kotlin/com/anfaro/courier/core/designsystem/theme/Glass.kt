package com.anfaro.courier.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Material You compatibility shim.
 *
 * The app no longer uses translucent glass surfaces or a blob backdrop:
 * surfaces are opaque tonal containers from the active color scheme.
 * These helpers remain so older call sites keep compiling while screens
 * migrate to direct `colorScheme` roles; [alpha] is ignored.
 */
@Composable
fun glassSurfaceColor(alpha: Float = 0.62f): Color =
    LocalCourierTokens.current.surfaceContainerLow

/** Hairline border color for tonal surfaces (Material You outlineVariant). */
@Composable
fun glassBorderColor(): Color = LocalCourierTokens.current.outlineVariant

/** Flat Material You backdrop: the active scheme's background color. */
@Composable
fun CourierBackground(modifier: Modifier = Modifier) {
    val tokens = LocalCourierTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background),
    )
}
