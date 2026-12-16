package com.anfaro.courier.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.theme.BrandBlue
import com.anfaro.courier.core.designsystem.theme.BrandCyan
import com.anfaro.courier.core.designsystem.theme.BrandIndigo
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeRoute(
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state = state)
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val jakarta = remember { ZoneId.of("Asia/Jakarta") }
    val now = remember { LocalTime.now(jakarta) }
    val greetingRes = when {
        now.hour < 11 -> R.string.home_greeting_morning
        now.hour < 18 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(locale) {
        java.time.ZonedDateTime.now(jakarta).format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale),
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroCard(
                modifier = Modifier.staggeredEnter(0),
                greeting = stringResource(greetingRes),
                userName = state.userName.ifBlank { stringResource(R.string.home_role_courier) },
                dateText = dateText,
                roleLabel = stringResource(
                    if (state.role == "superadmin") R.string.home_role_admin else R.string.home_role_courier,
                ),
            )
        }

        item {
            SectionHeader(
                title = stringResource(R.string.home_section_overview),
                modifier = Modifier.staggeredEnter(1),
            )
        }

        item {
            Column(
                modifier = Modifier.staggeredEnter(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_stat_customers),
                        value = state.customerCount,
                        icon = Icons.Outlined.Groups,
                        tint = BrandBlue,
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_stat_clusters),
                        value = state.clusterCount,
                        icon = Icons.Outlined.Hub,
                        tint = BrandIndigo,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_stat_visits),
                        value = state.visitCount,
                        icon = Icons.Outlined.Place,
                        tint = BrandCyan,
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_stat_sessions),
                        value = state.sessionCount,
                        icon = Icons.Outlined.Verified,
                        tint = Color(0xFF059669),
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.home_section_status),
                modifier = Modifier.staggeredEnter(3),
            )
        }

        item {
            CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(4)) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.home_sync_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.home_sync_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        StatusPill(
                            text = if (state.pendingChanges > 0) {
                                stringResource(R.string.home_pending_changes, state.pendingChanges)
                            } else {
                                stringResource(R.string.home_no_pending_changes)
                            },
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.home_section_activity),
                modifier = Modifier.staggeredEnter(5),
            )
        }

        item {
            CourierCard(modifier = Modifier.fillMaxWidth().staggeredEnter(6)) {
                EmptyState(
                    title = stringResource(R.string.home_recent_visits_empty_title),
                    body = stringResource(R.string.home_recent_visits_empty_body),
                )
            }
        }
    }
}

@Composable
private fun HeroCard(
    modifier: Modifier = Modifier,
    greeting: String,
    userName: String,
    dateText: String,
    roleLabel: String,
) {
    val locale = LocalConfiguration.current.locales[0]
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(listOf(BrandBlue, BrandIndigo, BrandCyan.copy(alpha = 0.9f))),
            )
            .padding(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateText.uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    contentColor = Color.White,
                ) {
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.92f),
            )
            Text(
                text = userName,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.home_hero_label).uppercase(locale),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    CourierCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(300)) { it / 2 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically(tween(240)) { -it / 2 })
                },
                label = "stat-value-$label",
            ) { animatedValue ->
                Text(
                    text = animatedValue.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = label.uppercase(locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
