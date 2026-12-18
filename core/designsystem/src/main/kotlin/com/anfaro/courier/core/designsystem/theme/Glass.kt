package com.anfaro.courier.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Material You backdrop: the active color scheme's flat background.
 * (Replaces the former translucent-glass + drifting-blob backdrop.)
 */
@Composable
fun CourierBackground(modifier: Modifier = Modifier) {
    val tokens = LocalCourierTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background),
    )
}
