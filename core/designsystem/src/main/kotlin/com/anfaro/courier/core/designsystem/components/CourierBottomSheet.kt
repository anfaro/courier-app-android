package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Maps a sheet offset to background-scale progress: 1 while fully
 * expanded, 0 once the sheet has travelled its full height. Invalid
 * geometry (unknown baseline / unmeasured sheet) reads as fully shown.
 */
internal fun sheetProgressForOffset(offset: Float, expandedOffset: Float?, sheetHeightPx: Int): Float {
    val baseline = expandedOffset ?: return 1f
    if (offset.isNaN() || sheetHeightPx <= 0) return 0f
    return (1f - (offset - baseline) / sheetHeightPx).coerceIn(0f, 1f)
}

/**
 * Shared progress for the "background scales down behind a bottom
 * sheet" effect. Provided at the shell root via [LocalSheetPresence];
 * sheets drive it (tween on show, offset tracking while dragging /
 * hiding), the shell reads it in its content `graphicsLayer`.
 */
class SheetPresenceState(private val scope: CoroutineScope) {
    val progress: Animatable<Float, *> = Animatable(0f)

    internal var activeSheets = 0
    private var fallbackJob: Job? = null

    fun onSheetMounted() {
        activeSheets++
    }

    fun onSheetGone() {
        activeSheets = (activeSheets - 1).coerceAtLeast(0)
        fallbackJob?.cancel()
        fallbackJob = scope.launch {
            if (activeSheets > 0) {
                progress.animateTo(1f, tween(220))
            } else if (progress.value.isNaN() || progress.value <= 0.45f) {
                // A NaN progress (from a teardown offset) would freeze the
                // background layer forever; snap back instead of animating.
                // Near-zero (tracking already followed the sheet most of
                // the way down) also snaps, so the restore never lags
                // behind the sheet's own exit animation.
                progress.snapTo(0f)
            } else {
                // Safety net: the last sheet leaving always restores the
                // background, whatever offset tracking managed to observe.
                progress.animateTo(0f, tween(140))
            }
        }
    }

    fun animateToShown() {
        fallbackJob?.cancel()
        fallbackJob = scope.launch { progress.animateTo(1f, tween(240)) }
    }

    fun cancelFallback() {
        fallbackJob?.cancel()
    }

    suspend fun snapTo(value: Float) {
        if (progress.value != value) progress.snapTo(value)
    }
}

val LocalSheetPresence = compositionLocalOf<SheetPresenceState?> { null }

/**
 * Modal bottom sheet that scales the underlying screen down while
 * shown (see [SheetPresenceState]). Unlike the raw [ModalBottomSheet],
 * visibility is driven by [show]: the sheet stays composed through
 * its exit animation and unmounts itself once hidden, so dismissal
 * by scrim tap, drag, or programmatically setting [show] = false all
 * animate. While dragging, the background progress follows the sheet
 * offset via [SheetState.requireOffset]. Requires
 * `skipPartiallyExpanded` semantics (binary anchors) for the mapping.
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
    val presence = LocalSheetPresence.current
    val handleHeightPx = with(LocalDensity.current) { 28.dp.toPx() }

    var mounted by remember { mutableStateOf(show) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }
    val showState by rememberUpdatedState(show)

    LaunchedEffect(show) {
        if (show) {
            mounted = true
        } else if (mounted && sheetState.targetValue != SheetValue.Hidden) {
            // M3's own scrim/drag dismiss already calls hide() before
            // notifying onDismissRequest; calling hide() again here would
            // run two concurrent animateTo calls on the same sheet state
            // and can leave the animation wedged mid-flight (sheet stuck
            // invisible-but-present, background stuck scaled). Only hide
            // when M3 isn't already heading to Hidden.
            sheetState.hide()
        }
    }

    LaunchedEffect(mounted) {
        if (!mounted) return@LaunchedEffect
        presence?.onSheetMounted()
        presence?.animateToShown()

        var goneNotified = false
        fun notifyGone() {
            if (!goneNotified) {
                goneNotified = true
                presence?.onSheetGone()
            }
        }

        var expandedOffset: Float? = null
        val tracking = launch {
            snapshotFlow { runCatching { sheetState.requireOffset() }.getOrNull() }
                .collect { offset ->
                    // NaN offsets during teardown must never reach the
                    // Animatable; onSheetGone() guarantees the reset.
                    if (offset == null || offset.isNaN()) return@collect
                    if (!sheetState.isAnimationRunning && sheetState.currentValue == SheetValue.Expanded) {
                        if (expandedOffset != offset) {
                            expandedOffset = offset
                            presence?.cancelFallback()
                        }
                        // A stale offset snap during opening can pin the
                        // background at partial scale (barely visible for
                        // short sheets); settling Expanded always tweens
                        // progress back to fully shown.
                        presence?.animateToShown()
                    }
                    val base = expandedOffset ?: return@collect
                    val totalHeight = sheetHeightPx + if (dragHandle != null) handleHeightPx.toInt() else 0
                    if (totalHeight <= 0) return@collect
                    presence?.snapTo(sheetProgressForOffset(offset, base, totalHeight))
                }
        }

        val goneWatcher = launch {
            snapshotFlow { sheetState.currentValue }.collect { value ->
                if (value == SheetValue.Hidden && !showState) {
                    mounted = false
                    notifyGone()
                }
            }
        }

        val fallbackUnmount = launch {
            // Exit deadline: if the sheet still hasn't settled Hidden
            // shortly after dismissal was requested (wedged animation),
            // force it hidden and unmount so neither the sheet window
            // nor the scaled background can stick.
            snapshotFlow { showState }.collect { shown ->
                if (!shown) {
                    delay(450)
                    if (!showState) {
                        // Force-unmount: ModalBottomSheet leaves the
                        // composition immediately, sheet window and all.
                        mounted = false
                        notifyGone()
                    }
                }
            }
        }

        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            tracking.cancel()
            goneWatcher.cancel()
            fallbackUnmount.cancel()
            // Disposal while shown (e.g. shell overlay switch unmounts
            // the whole route hosting this sheet): notify exactly once
            // so the presence refcount cannot leak and pin the
            // background scale-down until process death.
            notifyGone()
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
            Box(modifier = Modifier.onSizeChanged { sheetHeightPx = it.height }) {
                content()
            }
        }
    }
}
