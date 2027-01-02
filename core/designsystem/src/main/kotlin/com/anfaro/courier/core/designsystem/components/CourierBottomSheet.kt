package com.anfaro.courier.core.designsystem.components

import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Modal bottom sheet with stock M3 behavior (the underlying screen
 * stays put behind the scrim). Unlike the raw [ModalBottomSheet],
 * visibility is driven by [show]: the sheet stays composed through
 * its exit animation and unmounts itself once hidden, so dismissal
 * by scrim tap, drag, or programmatically setting [show] = false all
 * animate. Requires `skipPartiallyExpanded` semantics (binary
 * anchors).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierModalBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandle: (@Composable () -> Unit)? = { BottomSheetDefaults.DragHandle() },
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(show) }
    val showState by rememberUpdatedState(show)

    LaunchedEffect(show) {
        if (show) {
            mounted = true
        } else if (mounted && sheetState.targetValue != SheetValue.Hidden) {
            // M3's own scrim/drag dismiss already calls hide() before
            // notifying onDismissRequest; calling hide() again here would
            // run two concurrent animateTo calls on the same sheet state
            // and can leave the animation wedged mid-flight (sheet stuck
            // invisible-but-present). Only hide when M3 isn't already
            // heading to Hidden.
            sheetState.hide()
        }
    }

    LaunchedEffect(mounted) {
        if (!mounted) return@LaunchedEffect

        val goneWatcher = launch {
            snapshotFlow { sheetState.currentValue }.collect { value ->
                if (value == SheetValue.Hidden && !showState) {
                    mounted = false
                }
            }
        }

        val fallbackUnmount = launch {
            // Exit deadline: if the sheet still hasn't settled Hidden
            // shortly after dismissal was requested (wedged animation),
            // force an unmount so the sheet window can't stick.
            snapshotFlow { showState }.collect { shown ->
                if (!shown) {
                    delay(450)
                    if (!showState) {
                        // Force-unmount: ModalBottomSheet leaves the
                        // composition immediately, sheet window and all.
                        mounted = false
                    }
                }
            }
        }

        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            goneWatcher.cancel()
            fallbackUnmount.cancel()
        }
    }

    val resolvedContentColor = contentColor ?: contentColorFor(containerColor)
    if (mounted) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            dragHandle = dragHandle,
            containerColor = containerColor,
            contentColor = resolvedContentColor,
        ) {
            content()
        }
    }
}
