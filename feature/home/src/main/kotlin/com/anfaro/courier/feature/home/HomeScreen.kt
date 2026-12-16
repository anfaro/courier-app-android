package com.anfaro.courier.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.ThemeStyle
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeRoute(
    onOpenSessions: () -> Unit = {},
    onAddCustomer: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenEarnings: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenClusters: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onOpenSessions = onOpenSessions,
        onAddCustomer = onAddCustomer,
        onOpenGallery = onOpenGallery,
        onOpenEarnings = onOpenEarnings,
        onOpenCustomers = onOpenCustomers,
        onOpenClusters = onOpenClusters,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onOpenSessions: () -> Unit = {},
    onAddCustomer: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenEarnings: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenClusters: () -> Unit = {},
) {
    val tokens = LocalCourierTokens.current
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
    var showAllVisits by rememberSaveable { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero welcome (full width)
        item(span = { GridItemSpan(2) }) {
            HeroCard(
                modifier = Modifier.staggeredEnter(0),
                dateText = dateText,
                greeting = stringResource(greetingRes),
                userName = state.userName.ifBlank { "User" },
                locale = locale,
            )
        }

        // Stat cards (web grid flow: each spans one column)
        item {
            StatCard(
                modifier = Modifier.staggeredEnter(1),
                label = stringResource(R.string.home_stat_customers),
                value = state.customerCount,
                icon = Icons.Outlined.Groups,
                iconBg = Color(0xFF2563EB).copy(alpha = 0.10f),
                iconTint = Color(0xFF2563EB),
                pastelIndex = 0,
                onClick = onOpenCustomers,
            )
        }
        item {
            StatCard(
                modifier = Modifier.staggeredEnter(2),
                label = stringResource(R.string.home_stat_clusters),
                value = state.clusterCount,
                icon = Icons.Outlined.Place,
                iconBg = Color(0xFFEA580C).copy(alpha = 0.10f),
                iconTint = Color(0xFFEA580C),
                pastelIndex = 1,
                onClick = onOpenClusters,
            )
        }
        item {
            StatCard(
                modifier = Modifier.staggeredEnter(3),
                label = stringResource(R.string.home_stat_visits),
                value = state.visitCount,
                icon = Icons.Outlined.Check,
                iconBg = Color(0xFF059669).copy(alpha = 0.10f),
                iconTint = Color(0xFF059669),
                pastelIndex = 2,
                onClick = onOpenCustomers,
            )
        }

        // Earnings widget (full width)
        item(span = { GridItemSpan(2) }) {
            EarningsWidget(
                state = state,
                locale = locale,
                onClick = onOpenEarnings,
                modifier = Modifier.staggeredEnter(4),
            )
        }

        // Get started (only when no customers yet)
        if (state.customerCount == 0 && state.visitCount == 0) {
            item(span = { GridItemSpan(2) }) {
                GetStartedCard(modifier = Modifier.staggeredEnter(5))
            }
        }

        // Quick actions
        item {
            QuickActionCard(
                modifier = Modifier.staggeredEnter(6),
                title = stringResource(R.string.home_sessions_title),
                description = stringResource(R.string.home_live_route_desc),
                icon = Icons.Outlined.Inventory2,
                containerColor = Color(0xFF2563EB),
                iconTint = Color(0xFF2563EB),
                onClick = onOpenSessions,
            )
        }
        item {
            QuickActionCard(
                modifier = Modifier.staggeredEnter(7),
                title = stringResource(R.string.home_add_customer_title),
                description = stringResource(R.string.home_manage_db_desc),
                icon = Icons.Outlined.Add,
                containerColor = Color(0xFF059669),
                iconTint = Color(0xFF059669),
                onClick = onAddCustomer,
            )
        }

        // House gallery banner (full width)
        item(span = { GridItemSpan(2) }) {
            GalleryBannerCard(
                onClick = onOpenGallery,
                modifier = Modifier.staggeredEnter(8),
            )
        }

        // Recent visits (full width)
        item(span = { GridItemSpan(2) }) {
            RecentVisitsCard(
                visits = state.recentVisits,
                showAll = showAllVisits,
                onToggleShowAll = { showAllVisits = !showAllVisits },
                locale = locale,
                clay = tokens.style == ThemeStyle.CLAY,
                modifier = Modifier.staggeredEnter(9),
            )
        }

        // Secondary links
        item {
            SecondaryLinkCard(
                modifier = Modifier.staggeredEnter(10),
                title = stringResource(R.string.home_manage_db),
                description = stringResource(R.string.home_manage_db_desc),
                icon = Icons.Outlined.Groups,
                iconBg = Color(0xFF2563EB).copy(alpha = 0.10f),
                iconTint = Color(0xFF2563EB),
                pastelIndex = 3,
                onClick = onOpenCustomers,
            )
        }
        item {
            SecondaryLinkCard(
                modifier = Modifier.staggeredEnter(11),
                title = stringResource(R.string.home_clusters_title),
                description = stringResource(R.string.home_clusters_desc),
                icon = Icons.Outlined.Place,
                iconBg = Color(0xFFEA580C).copy(alpha = 0.10f),
                iconTint = Color(0xFFEA580C),
                pastelIndex = 4,
                onClick = onOpenClusters,
            )
        }

        // Keep the clay-pastel lookup referenced for non-clay themes too.
        item(span = { GridItemSpan(2) }) {
            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}

@Composable
private fun HeroCard(
    dateText: String,
    greeting: String,
    userName: String,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val clayPastel = tokens.pastels.getOrNull(5)
    val isClay = tokens.style == ThemeStyle.CLAY && clayPastel != null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (isClay) {
                    SolidBrush(clayPastel.first)
                } else {
                    Brush.linearGradient(
                        listOf(Color(0xFF2563EB), Color(0xFF2563EB), Color(0xFF4338CA)),
                    )
                },
            )
            .padding(24.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(176.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(160.dp)
                .background(Color(0xFF818CF8).copy(alpha = 0.20f), CircleShape),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = dateText.uppercase(locale),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = if (isClay) clayPastel.second.copy(alpha = 0.75f) else Color(0xFFBFDBFE),
            )
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (isClay) clayPastel.second else Color.White.copy(alpha = 0.92f),
            )
            Text(
                text = userName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (isClay) clayPastel.second else Color(0xFFDBEAFE),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun SolidBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))

@Composable
private fun StatCard(
    label: String,
    value: Int,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    pastelIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val clayPastel = if (tokens.style == ThemeStyle.CLAY) {
        tokens.pastels.getOrNull(pastelIndex)
    } else {
        null
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = clayPastel?.first ?: tokens.cardBg,
        contentColor = clayPastel?.second ?: tokens.textPrimary,
        border = if (clayPastel == null) BorderStroke(1.dp, tokens.cardBorder) else null,
        shadowElevation = tokens.cardElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (clayPastel != null) Color.White.copy(alpha = 0.45f) else iconBg,
                contentColor = clayPastel?.second ?: iconTint,
                modifier = Modifier.size(36.dp),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(300)) { it / 2 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically(tween(240)) { -it / 2 })
                },
                label = "home-stat-$label",
            ) { animatedValue ->
                Text(
                    text = animatedValue.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = clayPastel?.second ?: tokens.textPrimary,
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = clayPastel?.second?.copy(alpha = 0.75f) ?: tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EarningsWidget(
    state: HomeUiState,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val dark = tokens.dark
    if (state.earningsDelivered > 0) {
        val clayPastel = if (tokens.style == ThemeStyle.CLAY) tokens.pastels.getOrNull(2) else null
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(28.dp),
            color = clayPastel?.first ?: if (dark) Color(0xFF022C22).copy(alpha = 0.35f) else Color(0xFFECFDF5),
            contentColor = clayPastel?.second ?: Color(0xFF065F46),
            border = if (clayPastel == null) BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)) else null,
            shadowElevation = 1.dp,
        ) {
            Box(modifier = Modifier.padding(20.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(144.dp)
                        .background(Color(0xFFA7F3D0).copy(alpha = if (dark) 0.25f else 0.45f), CircleShape),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.home_current_earnings).uppercase(locale),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = clayPastel?.second?.copy(alpha = 0.8f) ?: Color(0xFF059669),
                    )
                    Text(
                        text = formatRupiahHome(state.earningsTotal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = clayPastel?.second ?: if (dark) Color(0xFF6EE7B7) else Color(0xFF065F46),
                    )
                    Text(
                        text = "${state.earningsDelivered} ${stringResource(R.string.home_packages_delivered)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clayPastel?.second?.copy(alpha = 0.75f) ?: Color(0xFF059669).copy(alpha = 0.8f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_view_earnings),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = clayPastel?.second ?: Color(0xFF059669),
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = clayPastel?.second ?: Color(0xFF059669),
                        )
                    }
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF047857))),
                )
                .clickable(onClick = onClick)
                .padding(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(144.dp)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.earnings_title).uppercase(locale),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFD1FAE5),
                    )
                    Text(
                        text = stringResource(R.string.home_current_earnings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.home_track_performance),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = Color.White,
                    contentColor = Color(0xFF059669),
                    shadowElevation = 4.dp,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payment,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GetStartedCard(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF4338CA))),
            )
            .padding(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.home_get_started),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
            GetStartedStep(
                number = "1",
                title = stringResource(R.string.home_add_first_customer),
                desc = stringResource(R.string.home_add_first_customer_desc),
            )
            GetStartedStep(
                number = "2",
                title = stringResource(R.string.home_organize_clusters),
                desc = stringResource(R.string.home_organize_clusters_desc),
            )
            GetStartedStep(
                number = "3",
                title = stringResource(R.string.home_start_session),
                desc = stringResource(R.string.home_start_session_desc),
            )
        }
    }
}

@Composable
private fun GetStartedStep(number: String, title: String, desc: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.20f),
            contentColor = Color.White,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = number, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Black)
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFBFDBFE),
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 168.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(144.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape),
        )
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                contentColor = iconTint,
                shadowElevation = 4.dp,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GalleryBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFF9333EA)),
                ),
            )
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(144.dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                contentColor = Color(0xFFE11D48),
                shadowElevation = 4.dp,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_gallery_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.home_gallery_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFE4E6),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun RecentVisitsCard(
    visits: List<RecentVisitItem>,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    locale: Locale,
    clay: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.home_recent_visits),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
        )
        if (visits.isEmpty()) {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.home_no_visits_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    val visible = if (showAll) visits else visits.take(3)
                    visible.forEachIndexed { index, visit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = Color(0xFF059669).copy(alpha = 0.12f),
                                contentColor = Color(0xFF059669),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = visit.customerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatVisitDate(visit.visitedAt, locale),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                            }
                            if (!visit.notes.isNullOrBlank()) {
                                Text(
                                    text = visit.notes.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 80.dp),
                                )
                            }
                        }
                        if (index < visible.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(tokens.cardBorder.copy(alpha = 0.6f)),
                            )
                        }
                    }
                    if (visits.size > 3) {
                        Text(
                            text = stringResource(
                                if (showAll) R.string.home_show_less else R.string.home_show_more,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onToggleShowAll)
                                .padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryLinkCard(
    title: String,
    description: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    pastelIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val clayPastel = if (tokens.style == ThemeStyle.CLAY) {
        tokens.pastels.getOrNull(pastelIndex)
    } else {
        null
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = clayPastel?.first ?: tokens.cardBg,
        contentColor = clayPastel?.second ?: tokens.textPrimary,
        border = if (clayPastel == null) BorderStroke(1.dp, tokens.cardBorder) else null,
        shadowElevation = tokens.cardElevation,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = if (clayPastel != null) Color.White.copy(alpha = 0.45f) else iconBg,
                contentColor = clayPastel?.second ?: iconTint,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = clayPastel?.second ?: tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = clayPastel?.second?.copy(alpha = 0.75f) ?: tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = tokens.textSecondary.copy(alpha = 0.5f),
            )
        }
    }
}

private fun formatRupiahHome(amount: Long): String =
    "Rp " + String.format(Locale("in", "ID"), "%,d", amount)

private fun formatVisitDate(millis: Long, locale: Locale): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(DateTimeFormatter.ofPattern("d MMM HH:mm", locale))
