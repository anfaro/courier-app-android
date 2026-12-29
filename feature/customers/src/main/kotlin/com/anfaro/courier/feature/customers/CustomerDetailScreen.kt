package com.anfaro.courier.feature.customers

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.designsystem.components.StatusBarSegment
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.photoSourceOf
import com.anfaro.courier.core.designsystem.components.PhotoSourceBadge
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import com.anfaro.courier.core.designsystem.components.StatusLegendRow
import com.anfaro.courier.core.designsystem.components.StatusStackedBar
import com.anfaro.courier.core.designsystem.components.CourierPageHeader
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CustomerDetailScreen(
    detail: CustomerDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onShare: ((String?) -> Unit) -> Unit,
    onOpenCluster: (String) -> Unit,
    onOpenSession: (String) -> Unit,
    onCheckOut: (String, (Result<Unit>) -> Unit) -> Unit,
    onOpenDeliveryHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val customer = detail.customer
    val context = LocalContext.current
    val notify = rememberCourierNotifier()
    val tokens = LocalCourierTokens.current
    val locale = LocalConfiguration.current.locales[0]
    var checkOutBusy by remember(customer.id) { mutableStateOf(false) }
    val linkCopiedText = stringResource(R.string.customer_share_link_copied)
    val checkOutFailedText = stringResource(R.string.customer_check_out_failed)
    val phoneDigits = customer.phoneNumber?.filter { it.isDigit() }.orEmpty()

    val shareAction: () -> Unit = {
        onShare { url ->
            if (url != null) {
                val clipboard = context.getSystemService(
                    android.content.Context.CLIPBOARD_SERVICE,
                ) as? android.content.ClipboardManager
                clipboard?.setPrimaryClip(
                    android.content.ClipData.newPlainText("share", url),
                )
                notify(linkCopiedText)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Custom full-bleed app bar, mirroring the session-detail bar:
        // the shell hides its own header while this screen is open
        // (single-pane) and this bar applies the status-bar inset.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 1.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_customer_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "#${customer.id}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        IconButton(
                            onClick = shareAction,
                            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.customer_detail_share),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_customer_edit),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEnter(0),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (phoneDigits.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF25D366),
                            contentColor = Color.White,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phoneDigits"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "WA",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEnter(1),
                    shape = RoundedCornerShape(40.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = tokens.textPrimary,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    shadowElevation = 0.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CustomerPhotos(photos = detail.photos)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DetailLabel(text = stringResource(R.string.customer_detail_address))
                            Text(
                                text = customer.address,
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        val lat = customer.latitude?.trim().orEmpty()
                        val lng = customer.longitude?.trim().orEmpty()
                        if (lat.isNotEmpty() && lng.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"),
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(stringResource(R.string.customer_detail_navigate))
                            }
                        }
                        }
                        if (!customer.landmark.isNullOrBlank()) {
                            TintedInfoBox(
                                label = stringResource(R.string.customer_detail_landmark),
                                value = customer.landmark.orEmpty(),
                                container = MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.dark) 0.18f else 0.08f),
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                labelColor = if (tokens.dark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        if (!customer.accessInfo.isNullOrBlank()) {
                            TintedInfoBox(
                                label = stringResource(R.string.customer_detail_access),
                                value = customer.accessInfo.orEmpty(),
                                container = MaterialTheme.colorScheme.secondary.copy(alpha = if (tokens.dark) 0.18f else 0.08f),
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                                labelColor = if (tokens.dark) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (!customer.notes.isNullOrBlank()) {
                            TintedInfoBox(
                                label = stringResource(R.string.customer_detail_notes),
                                value = customer.notes.orEmpty(),
                                container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = if (tokens.dark) 0.18f else 0.08f),
                                borderColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.25f),
                                labelColor = if (tokens.dark) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        if (detail.clusters.isNotEmpty()) {
                            Row(
                                modifier = Modifier.padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                detail.clusters.forEach { cluster ->
                                    Surface(
                                        modifier = Modifier.clickable { onOpenCluster(cluster.id) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = if (tokens.dark) 0.22f else 0.08f),
                                        contentColor = if (tokens.dark) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Inventory2,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = cluster.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.customer_detail_no_clusters).uppercase(locale),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = tokens.textSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }

            item {
                DeliveryPerformanceCard(detail = detail, modifier = Modifier.staggeredEnter(2))
            }

            item {
                TimelineCard(
                    createdAt = customer.createdAt,
                    updatedAt = customer.updatedAt,
                    locale = locale,
                    modifier = Modifier.staggeredEnter(3),
                )
            }

            if (detail.sessionHistory.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.staggeredEnter(4),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.customer_detail_delivery_history).uppercase(locale),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.textSecondary,
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenDeliveryHistory),
                            shape = RoundedCornerShape(40.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = tokens.textPrimary,
                            border = BorderStroke(1.dp, tokens.cardBorder),
                            shadowElevation = 0.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(44.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.customer_detail_delivery_history),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.customer_history_summary,
                                            detail.sessionHistory.size,
                                            detail.totalPackages,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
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
                }
            }

            item {
                VisitHistorySection(
                    visits = detail.visits,
                    activeVisit = detail.activeVisit,
                    checkOutBusy = checkOutBusy,
                    onCheckInClick = {},
                    onCheckOut = { visit: CustomerVisitEntity ->
                        checkOutBusy = true
                        onCheckOut(visit.id) { result ->
                            checkOutBusy = false
                            result.onFailure {
notify(it.message ?: checkOutFailedText)
                            }
                        }
                    },
                    showCheckIn = false,
                )
            }
        }
    }
}

@Composable
private fun customerPhotoSourceLabel(source: com.anfaro.courier.core.designsystem.components.PhotoSource): String =
    stringResource(
        when (source) {
            com.anfaro.courier.core.designsystem.components.PhotoSource.LOCAL -> R.string.customer_photo_source_local
            com.anfaro.courier.core.designsystem.components.PhotoSource.CLOUD_R2 -> R.string.customer_photo_source_r2
            com.anfaro.courier.core.designsystem.components.PhotoSource.CLOUD_IMGBB -> R.string.customer_photo_source_imgbb
            com.anfaro.courier.core.designsystem.components.PhotoSource.CLOUD_IIMG -> R.string.customer_photo_source_iimg
            com.anfaro.courier.core.designsystem.components.PhotoSource.REMOTE -> R.string.customer_photo_source_remote
        },
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerPhotos(photos: List<String>) {
    val tokens = LocalCourierTokens.current
    var fullPhotoUrl by remember(photos) { mutableStateOf<String?>(null) }
    val displayPhotos = photos.filter {
        it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
    }
    if (displayPhotos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.surfaceHover),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = tokens.textSecondary.copy(alpha = 0.6f),
            )
        }
        return
    }
    if (displayPhotos.size == 1) {
        val url = displayPhotos.first()
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                error = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.surfaceHover)
                    .clickable { fullPhotoUrl = url },
            )
            PhotoSourceBadge(
                source = photoSourceOf(url),
                label = customerPhotoSourceLabel(photoSourceOf(url)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            )
        }
    } else {
        val pagerState = rememberPagerState(pageCount = { displayPhotos.size })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(tokens.surfaceHover),
                ) { page ->
                    AsyncImage(
                        model = displayPhotos[page],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholder = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                        error = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { fullPhotoUrl = displayPhotos[page] },
                    )
                }
                val currentUrl = displayPhotos[pagerState.currentPage.coerceIn(0, displayPhotos.lastIndex)]
                PhotoSourceBadge(
                    source = photoSourceOf(currentUrl),
                    label = customerPhotoSourceLabel(photoSourceOf(currentUrl)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                displayPhotos.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                            .background(
                                color = if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    tokens.textSecondary.copy(alpha = 0.4f)
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }

    var shownPhotoUrl by remember { mutableStateOf(fullPhotoUrl) }
    SideEffect { if (fullPhotoUrl != null) shownPhotoUrl = fullPhotoUrl }
    val effectivePhotoUrl = fullPhotoUrl ?: shownPhotoUrl
    CourierModalBottomSheet(
        show = fullPhotoUrl != null,
        onDismissRequest = { fullPhotoUrl = null },
    ) {
        val url = effectivePhotoUrl ?: return@CourierModalBottomSheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CourierSpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.customer_photo_full_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    PhotoSourceBadge(
                        source = photoSourceOf(url),
                        label = customerPhotoSourceLabel(photoSourceOf(url)),
                    )
                }
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    placeholder = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                    error = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(tokens.surfaceHover),
                )
                Text(
                    text = url.substringAfterLast("/").ifBlank { url },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
}

@Composable
private fun DetailLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = LocalCourierTokens.current.textSecondary.copy(alpha = 0.65f),
    )
}

@Composable
private fun TintedInfoBox(
    label: String,
    value: String,
    container: Color,
    borderColor: Color,
    labelColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = LocalCourierTokens.current.textPrimary,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = labelColor,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = LocalCourierTokens.current.textPrimary,
            )
        }
    }
}

@Composable
private fun DeliveryPerformanceCard(
    detail: CustomerDetailUiState,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    val scheme = MaterialTheme.colorScheme
    val percent = detail.deliveredPercent
    val total = detail.totalPackages
    val tierColor = when {
        percent >= 85 -> scheme.tertiary
        percent >= 50 -> scheme.secondary
        else -> scheme.error
    }
    val tierLabelRes = when {
        percent >= 85 -> R.string.customer_tier_high
        percent >= 50 -> R.string.customer_tier_medium
        else -> R.string.customer_tier_low
    }
    fun pct(count: Int): Int = if (total > 0) (count * 100f / total).toInt() else 0
    fun fraction(count: Int): Float = if (total > 0) count.toFloat() / total.toFloat() else 0f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = scheme.surfaceContainerLow,
        contentColor = tokens.textPrimary,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = tokens.textSecondary,
                )
                Text(
                    text = stringResource(R.string.customer_detail_delivery_performance).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.textSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = tierColor,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(tierColor, CircleShape),
                        )
                        Text(
                            text = stringResource(tierLabelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = tierColor,
                        )
                    }
                    Text(
                        text = if (total > 0) {
                            "${detail.deliveredPackages} of $total ${stringResource(R.string.customer_detail_packages_delivered)}"
                        } else {
                            stringResource(R.string.customer_detail_no_delivery_data)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
            }

            if (total > 0) {
                StatusStackedBar(
                    segments = listOf(
                        StatusBarSegment(scheme.tertiary, fraction(detail.deliveredPackages)),
                        StatusBarSegment(scheme.error, fraction(detail.returnedPackages)),
                        StatusBarSegment(scheme.secondary, fraction(detail.rescheduledPackages)),
                        StatusBarSegment(scheme.surfaceVariant, fraction(detail.pendingPackages)),
                    ),
                    height = 14.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusLegendRow(
                        color = scheme.tertiary,
                        label = stringResource(R.string.delivery_status_delivered),
                        count = detail.deliveredPackages,
                        percent = pct(detail.deliveredPackages),
                    )
                    StatusLegendRow(
                        color = scheme.error,
                        label = stringResource(R.string.delivery_status_returned),
                        count = detail.returnedPackages,
                        percent = pct(detail.returnedPackages),
                    )
                    StatusLegendRow(
                        color = scheme.secondary,
                        label = stringResource(R.string.delivery_status_rescheduled),
                        count = detail.rescheduledPackages,
                        percent = pct(detail.rescheduledPackages),
                    )
                    StatusLegendRow(
                        color = scheme.surfaceVariant,
                        label = stringResource(R.string.delivery_status_pending),
                        count = detail.pendingPackages,
                        percent = pct(detail.pendingPackages),
                    )
                }
            }
        }
    }
}

private fun Modifier.borderTile(color: Color): Modifier = border(4.dp, color, CircleShape)

@Composable
private fun TimelineCard(
    createdAt: Long?,
    updatedAt: Long?,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = tokens.textPrimary,
        border = BorderStroke(1.dp, tokens.cardBorder),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.customer_detail_record_timeline).uppercase(locale),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textSecondary.copy(alpha = 0.6f),
            )
            TimelineEntry(
                dotColor = MaterialTheme.colorScheme.primary,
                title = stringResource(R.string.customer_detail_profile_created),
                date = formatTimelineDate(createdAt, locale),
                showLine = true,
            )
            TimelineEntry(
                dotColor = MaterialTheme.colorScheme.tertiary,
                title = stringResource(R.string.customer_detail_last_update),
                date = formatTimelineDate(updatedAt, locale),
                showLine = false,
            )
        }
    }
}

@Composable
private fun TimelineEntry(
    dotColor: Color,
    title: String,
    date: String,
    showLine: Boolean,
) {
    val tokens = LocalCourierTokens.current
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(dotColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(dotColor, CircleShape)
                        .borderTile(tokens.cardBg),
                )
            }
            if (showLine) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(tokens.cardBorder),
                )
            }
        }
        Column(modifier = Modifier.padding(top = 2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
            )
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        }
    }
}

private fun formatTimelineDate(millis: Long?, locale: Locale): String {
    if (millis == null) return "-"
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("Asia/Jakarta"))
        .format(DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm", locale))
}

private fun formatHistoryDate(date: String, locale: Locale): String =
    runCatching {
        LocalDate.parse(date.take(10)).format(
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID")),
        )
    }.getOrDefault(date)
