package com.anfaro.courier.feature.clusters

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.dao.ClusterWithCount
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.theme.staggeredEnter

@Composable
fun ClustersRoute(
    onClusterDetailOpen: (Boolean) -> Unit = {},
    openClusterId: String? = null,
    onOpenClusterConsumed: () -> Unit = {},
    // (customerId, originClusterId) — origin set when opened from a
    // cluster detail so customer-detail back can return there.
    onOpenCustomer: (String, String?) -> Unit = { _, _ -> },
    viewModel: ClustersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    val detail by viewModel.detailState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(openClusterId, state.clusters) {
        if (!openClusterId.isNullOrBlank()) {
            viewModel.openClusterDetails(openClusterId)
            onOpenClusterConsumed()
        }
    }

    val detailState = detail
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onClusterDetailOpen(false) }
    }
    // Retained snapshot so the outgoing detail keeps rendering its
    // cluster during the exit transition after detailState clears.
    var shownDetail by remember { mutableStateOf(detail) }
    androidx.compose.runtime.SideEffect { if (detail != null) shownDetail = detail }
    val effectiveDetail = detail ?: shownDetail

    val predictiveBack = remember { androidx.compose.animation.core.Animatable(0f) }
    var predictiveCompleted by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = detail != null) { progress ->
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            viewModel.closeClusterDetails()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(0f, tween(180))
            throw e
        }
    }
    LaunchedEffect(detail?.cluster?.cluster?.id) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(0f, tween(220))
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expandedTwoPane = maxWidth >= 840.dp && detailState != null
        LaunchedEffect(detailState?.cluster?.cluster?.id, expandedTwoPane) {
            onClusterDetailOpen(detailState != null && !expandedTwoPane)
        }
        if (expandedTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.42f)) {
                    val isSyncingList by viewModel.isSyncing.collectAsStateWithLifecycle()
                    ClustersScreen(
                        state = state,
                        onAddCluster = viewModel::openNewCluster,
                        onEditCluster = viewModel::openEditor,
                        onOpenCluster = viewModel::openClusterDetails,
                        onOpenCustomer = { customerId -> onOpenCustomer(customerId, null) },
                        isRefreshing = isSyncingList,
                        onRefresh = viewModel::refreshSync,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(com.anfaro.courier.core.designsystem.theme.LocalCourierTokens.current.cardBorder.copy(alpha = 0.6f)),
                )
                Box(modifier = Modifier.weight(0.58f)) {
                    ClusterDetailScreen(
                        detail = detailState!!,
                        onBack = viewModel::closeClusterDetails,
                        onEdit = { viewModel.openEditor(detailState.cluster.cluster) },
                        onOpenCustomer = { customerId ->
                            onOpenCustomer(customerId, detailState.cluster.cluster.id)
                        },
                    )
                }
            }
        } else {
            val destination = if (detailState != null || openClusterId != null) "detail" else "list"
            AnimatedContent(
                targetState = destination,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Match the customer/session detail predictive-back
                        // language: scale down slightly with the gesture.
                        val prog = predictiveBack.value
                        alpha = 1f - 0.15f * prog
                        scaleX = 1f - 0.06f * prog
                        scaleY = 1f - 0.06f * prog
                    },
                transitionSpec = {
                    val emphasized = CourierMotion.emphasized<androidx.compose.ui.unit.IntOffset>()
                    when {
                        predictiveCompleted ->
                            fadeIn(animationSpec = tween(200)) togetherWith
                                fadeOut(animationSpec = tween(200))

                        targetState == "detail" && initialState == "list" ->
                            (slideInVertically(emphasized) { it } +
                                fadeIn(animationSpec = tween(220))) togetherWith
                                fadeOut(animationSpec = tween(180))

                        targetState == "list" && initialState == "detail" ->
                            fadeIn(animationSpec = tween(180)) togetherWith
                                (slideOutVertically(emphasized) { it } +
                                    fadeOut(animationSpec = tween(220)))

                        else ->
                            fadeIn(animationSpec = tween(180)) togetherWith
                                fadeOut(animationSpec = tween(180))
                    }
                },
                label = "clusters-route",
            ) { current ->
                if (current == "detail" && effectiveDetail != null) {
                    ClusterDetailScreen(
                        detail = effectiveDetail!!,
                        onBack = viewModel::closeClusterDetails,
                        onEdit = { viewModel.openEditor(effectiveDetail!!.cluster.cluster) },
                        onOpenCustomer = { customerId ->
                            onOpenCustomer(customerId, effectiveDetail!!.cluster.cluster.id)
                        },
                    )
                } else {
                    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
                    ClustersScreen(
                        state = state,
                        onAddCluster = viewModel::openNewCluster,
                        onEditCluster = viewModel::openEditor,
                        onOpenCluster = viewModel::openClusterDetails,
                        onOpenCustomer = { customerId -> onOpenCustomer(customerId, null) },
                        isRefreshing = isSyncing,
                        onRefresh = viewModel::refreshSync,
                    )
                }
            }
        }
    }

    ClusterEditorDialog(
            state = editor,
            onDismiss = viewModel::dismissEditor,
            onNameChange = viewModel::onNameChange,
            onNotesChange = viewModel::onNotesChange,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
        )
}

@Composable
fun ClustersScreen(
    state: ClustersUiState,
    onAddCluster: () -> Unit,
    onEditCluster: (ClusterEntity) -> Unit,
    onOpenCluster: (String) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pullRefreshState = rememberPullToRefreshState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val clustersReveal = rememberPagedReveal(resetKey = Unit)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(isRefreshing, pullRefreshState, onRefresh = onRefresh),
            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.cluster_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                )
            }
            if (state.clusters.isEmpty()) {
                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        EmptyState(
                            title = stringResource(R.string.cluster_empty_title),
                            body = stringResource(R.string.cluster_empty_body),
                        )
                    }
                }
            } else {
                itemsIndexed(state.clusters.take(clustersReveal.visibleCount), key = { _, item -> item.cluster.id }) { index, item ->
                    ClusterCard(
                        modifier = Modifier.animateItem().staggeredEnter(index),
                        item = item,
                        onClick = { onOpenCluster(item.cluster.id) },
                        onEditClick = { onEditCluster(item.cluster) },
                    )
                }
                if (clustersReveal.visibleCount < state.clusters.size) {
                    item {
                        PagedLoadMoreFooter(hasMore = true, onLoadMore = clustersReveal::loadMore)
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddCluster,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
                    .size(64.dp),
                shape = RoundedCornerShape(20.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.cd_cluster_add),
            )
        }
    }
}

@Composable
private fun ClusterCard(
    modifier: Modifier = Modifier,
    item: ClusterWithCount,
    onClick: () -> Unit,
    onEditClick: () -> Unit = onClick,
) {
    CourierCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.cluster.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.cluster_customer_count, item.customerCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_cluster_edit),
                    )
                }
            }
            val notes = item.cluster.notes
            if (!notes.isNullOrBlank()) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClusterEditorDialog(
    state: ClusterEditorState?,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
) {
    var shownState by remember { mutableStateOf(state) }
    SideEffect { if (state != null) shownState = state }
    val effectiveState = state ?: shownState

    CourierModalBottomSheet(
        show = state != null,
        onDismissRequest = onDismiss,
    ) {
        val state = effectiveState ?: return@CourierModalBottomSheet
        var confirmDelete by remember(state.clusterId) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (state.isExisting) R.string.cluster_edit_title else R.string.cluster_new_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !state.isSaving) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_cluster_close),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.cluster_name)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = onNotesChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.cluster_notes)) },
                        shape = MaterialTheme.shapes.medium,
                    )
                    val error = state.error
                    if (!error.isNullOrBlank()) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isExisting) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            enabled = !state.isSaving,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.cluster_delete))
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !state.isSaving,
                        ) {
                            Text(stringResource(R.string.cluster_cancel))
                        }
                        Button(
                            onClick = onSave,
                            enabled = !state.isSaving,
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(stringResource(R.string.cluster_save))
                            }
                        }
                    }
                }
            }

    if (confirmDelete) {
        val clusterId = state.clusterId
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.cluster_delete_title)) },
            text = { Text(stringResource(R.string.cluster_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        if (clusterId != null) onDelete(clusterId)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.cluster_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cluster_cancel))
                }
            },
        )
    }
        }
}
