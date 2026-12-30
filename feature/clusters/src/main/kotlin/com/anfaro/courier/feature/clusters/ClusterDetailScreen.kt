package com.anfaro.courier.feature.clusters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import com.anfaro.courier.core.designsystem.components.CourierDetailBarAction
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.staggeredEnter

@Composable
fun ClusterDetailScreen(
    detail: ClusterDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenCustomer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val cluster = detail.cluster.cluster
    var memberQuery by remember(detail.cluster.cluster.id) { mutableStateOf("") }
    val visibleMembers = remember(detail.members, memberQuery) {
        val q = memberQuery.trim().lowercase()
        if (q.isEmpty()) {
            detail.members
        } else {
            detail.members.filter { member ->
                member.name.lowercase().contains(q) ||
                    member.address.lowercase().contains(q) ||
                    member.phoneNumber.orEmpty().lowercase().contains(q)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Shared full-bleed detail app bar (see CourierDetailAppBar):
        // the shell hides its own header while this screen is open
        // (single-pane).
        CourierDetailAppBar(
            title = cluster.name,
            subtitle = "#${cluster.id} · " +
                pluralStringResource(R.plurals.cluster_detail_members_count, detail.cluster.customerCount, detail.cluster.customerCount),
            onBack = onBack,
            backContentDescription = stringResource(R.string.cd_cluster_back),
        ) {
            CourierDetailBarAction(
                onClick = onEdit,
                icon = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.cd_cluster_edit),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!cluster.notes.isNullOrBlank()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEnter(0),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = if (tokens.dark) 0.16f else 0.07f),
                        contentColor = tokens.textPrimary,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.cluster_notes).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = cluster.notes.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary,
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.staggeredEnter(1),
                ) {
                    Text(
                        text = stringResource(R.string.cluster_detail_customers),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                    )
                    Surface(
                        shape = CircleShape,
                        color = tokens.surfaceHover,
                        contentColor = tokens.textSecondary,
                    ) {
                        Text(
                            text = detail.members.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (detail.members.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = memberQuery,
                        onValueChange = { memberQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = { Text(stringResource(R.string.cluster_members_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }

            if (visibleMembers.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.cluster_members_empty_title),
                        body = stringResource(R.string.cluster_members_empty_body),
                    )
                }
            }

            itemsIndexed(visibleMembers, key = { _, member -> member.id }) { index, member ->
                CourierCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .staggeredEnter(index + 2)
                        .clickable { onOpenCustomer(member.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = member.name.firstOrNull()?.uppercase() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (member.address.isNotBlank()) {
                                Text(
                                    text = member.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!member.phoneNumber.isNullOrBlank()) {
                                Text(
                                    text = member.phoneNumber.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = tokens.textSecondary.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}
