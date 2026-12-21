package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Host state for the app-wide snackbar, provided by the shell
 * (CourierRoot). Null outside the main scaffold (e.g. auth/previews),
 * in which case notifications are no-ops.
 */
val LocalCourierSnackbarHostState = staticCompositionLocalOf<SnackbarHostState?> { null }

/**
 * Returns a `(String) -> Unit` that shows a snackbar message, replacing
 * ad-hoc Toasts for save/sync/upload feedback. Keeps motion: dismisses
 * any currently shown snackbar first so rapid results don't queue up.
 */
@Composable
fun rememberCourierNotifier(): (String) -> Unit {
    val hostState = LocalCourierSnackbarHostState.current
    val scope = rememberCoroutineScope()
    return remember(hostState, scope) {
        { message: String ->
            scope.launch {
                hostState?.currentSnackbarData?.dismiss()
                hostState?.showSnackbar(message)
            }
        }
    }
}

/** Spacing scale shared across screens (4/8/12/16/20/24/32dp). */
object CourierSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val huge = 32.dp
}

/** Pulsing placeholder block used inside skeleton rows. */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val transition = rememberInfiniteTransition(label = "skeleton-pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton-alpha",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)),
    )
}

/** A few shimmering card rows shown while list data loads. */
@Composable
fun SkeletonRows(
    count: Int = 4,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(CourierSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CourierSpacing.md),
    ) {
        repeat(count) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CourierSpacing.md),
            ) {
                SkeletonBox(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CourierSpacing.sm),
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(14.dp),
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(12.dp),
                    )
                }
                SkeletonBox(
                    modifier = Modifier
                        .size(width = 52.dp, height = 24.dp),
                    shape = CircleShape,
                )
            }
        }
    }
}

/**
 * Incremental reveal state for huge local lists: render only the first
 * [visibleCount] items, extend by [pageSize] when the footer sentinel
 * scrolls into view. Reset whenever [resetKey] changes (search/filter/sort).
 */
class PagedRevealState(private val pageSize: Int) {
    var visibleCount by androidx.compose.runtime.mutableStateOf(pageSize)
        private set

    fun loadMore() {
        visibleCount += pageSize
    }

    fun reset() {
        visibleCount = pageSize
    }
}

@Composable
fun rememberPagedReveal(resetKey: Any?, pageSize: Int = 50): PagedRevealState {
    val state = remember(pageSize) { PagedRevealState(pageSize) }
    androidx.compose.runtime.LaunchedEffect(resetKey) { state.reset() }
    return state
}

/** Sentinel footer for paged lazy lists: spinner that loads the next page on composition. */
@Composable
fun PagedLoadMoreFooter(hasMore: Boolean, onLoadMore: () -> Unit) {
    if (hasMore) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onLoadMore() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
            )
        }
    }
}
