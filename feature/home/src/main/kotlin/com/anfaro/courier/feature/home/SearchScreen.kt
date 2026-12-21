package com.anfaro.courier.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.CourierSearchField
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SearchRoute(
    onOpenCustomer: (String) -> Unit = {},
    onOpenCluster: (String) -> Unit = {},
    onOpenSession: (String) -> Unit = {},
    onOpenStaff: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        modifier = modifier,
        onQueryChange = viewModel::onQueryChange,
        onTabChange = viewModel::onTabChange,
        onOpenCustomer = onOpenCustomer,
        onOpenCluster = onOpenCluster,
        onOpenSession = onOpenSession,
        onOpenStaff = onOpenStaff,
    )
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit,
    onTabChange: (SearchTab) -> Unit,
    onOpenCustomer: (String) -> Unit,
    onOpenCluster: (String) -> Unit,
    onOpenSession: (String) -> Unit,
    onOpenStaff: (String) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    val query = state.query.trim()
    val showTab = when (state.tab) {
        SearchTab.ALL -> true
        SearchTab.CUSTOMERS -> state.customers.isNotEmpty()
        SearchTab.CLUSTERS -> state.clusters.isNotEmpty()
        SearchTab.SESSIONS -> state.sessions.isNotEmpty()
        SearchTab.STAFF -> state.staff.isNotEmpty()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            CourierSearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.search_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }

        val searchReveal = rememberPagedReveal(resetKey = state.query)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (query.isNotBlank()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.totalCount.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = stringResource(R.string.search_results),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchTabChip(
                            label = stringResource(R.string.search_all_tab),
                            selected = state.tab == SearchTab.ALL,
                            onClick = { onTabChange(SearchTab.ALL) },
                        )
                        SearchTabChip(
                            label = stringResource(R.string.search_customers_tab),
                            selected = state.tab == SearchTab.CUSTOMERS,
                            onClick = { onTabChange(SearchTab.CUSTOMERS) },
                        )
                        SearchTabChip(
                            label = stringResource(R.string.search_clusters_tab),
                            selected = state.tab == SearchTab.CLUSTERS,
                            onClick = { onTabChange(SearchTab.CLUSTERS) },
                        )
                        SearchTabChip(
                            label = stringResource(R.string.search_sessions_tab),
                            selected = state.tab == SearchTab.SESSIONS,
                            onClick = { onTabChange(SearchTab.SESSIONS) },
                        )
                        if (state.isSuperAdmin) {
                            SearchTabChip(
                                label = stringResource(R.string.search_staff_tab),
                                selected = state.tab == SearchTab.STAFF,
                                onClick = { onTabChange(SearchTab.STAFF) },
                            )
                        }
                    }
                }
            }

            when {
                query.isBlank() -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.search_empty_heading),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.search_empty_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                    }
                }
                !showTab && state.totalCount == 0 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.search_no_matches_heading),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.search_no_matches_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                    }
                }
                else -> {
                    if (state.customers.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "${stringResource(R.string.search_customers_label)} (${state.customers.size})",
                            )
                        }
                        items(state.customers.take(searchReveal.visibleCount), key = { "customer-" + it.id }) { customer ->
                            SearchResultRow(
                                modifier = Modifier.staggeredEnter(0),
                                title = customer.name,
                                subtitle = customer.address,
                                icon = {
                                    CircleLetter(
                                        text = customer.name.firstOrNull()?.uppercase() ?: "?",
                                        bg = MaterialTheme.colorScheme.primaryContainer,
                                        fg = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                },
                                onClick = { onOpenCustomer(customer.id) },
                            )
                        }
                    }
                    if (state.clusters.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "${stringResource(R.string.search_clusters_label)} (${state.clusters.size})",
                            )
                        }
                        items(state.clusters.take(searchReveal.visibleCount), key = { "cluster-" + it.id }) { cluster ->
                            SearchResultRow(
                                modifier = Modifier.staggeredEnter(1),
                                title = cluster.name,
                                subtitle = cluster.notes.orEmpty(),
                                icon = {
                                    CircleIcon(
                                        icon = { tint -> Icon(Icons.Outlined.Place, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp)) },
                                        bg = MaterialTheme.colorScheme.tertiaryContainer,
                                        fg = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                },
                                onClick = { onOpenCluster(cluster.id) },
                            )
                        }
                    }
                    if (state.sessions.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "${stringResource(R.string.search_sessions_label)} (${state.sessions.size})",
                            )
                        }
                        items(state.sessions.take(searchReveal.visibleCount), key = { "session-" + it.id }) { session ->
                            SearchResultRow(
                                modifier = Modifier.staggeredEnter(2),
                                title = formatSessionDate(session.date, locale),
                                subtitle = "${session.deliveredPackages}/${session.totalPackages} delivered",
                                icon = {
                                    CircleIcon(
                                        icon = { tint -> Icon(Icons.Outlined.Route, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp)) },
                                        bg = MaterialTheme.colorScheme.primaryContainer,
                                        fg = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                },
                                onClick = { onOpenSession(session.id) },
                            )
                        }
                    }
                    if (state.staff.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "${stringResource(R.string.search_staff_label)} (${state.staff.size})",
                            )
                        }
                        items(state.staff.take(searchReveal.visibleCount), key = { "staff-" + it.id }) { user ->
                            SearchResultRow(
                                modifier = Modifier.staggeredEnter(3),
                                title = user.name,
                                subtitle = "${user.email} · ${user.role}",
                                icon = {
                                    CircleLetter(
                                        text = user.name.firstOrNull()?.uppercase() ?: "?",
                                        bg = MaterialTheme.colorScheme.secondaryContainer,
                                        fg = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                },
                                onClick = { onOpenStaff(user.id) },
                            )
                        }
                    }
                    if (searchReveal.visibleCount < maxOf(state.customers.size, state.clusters.size, state.sessions.size, state.staff.size)) {
                        item {
                            PagedLoadMoreFooter(hasMore = true, onLoadMore = searchReveal::loadMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        },
    )
}

@Composable
private fun CircleLetter(text: String, bg: Color, fg: Color) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = bg,
        contentColor = fg,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CircleIcon(
    icon: @Composable (Color) -> Unit,
    bg: Color,
    fg: Color,
) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = bg,
        contentColor = fg,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            icon(fg)
        }
    }
}

@Composable
private fun SearchResultRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CourierCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatSessionDate(date: String, locale: Locale): String =
    runCatching {
        LocalDate.parse(date.take(10)).format(
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale),
        )
    }.getOrDefault(date)
