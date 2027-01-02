package com.anfaro.courier.feature.gallery

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.anfaro.courier.core.designsystem.components.HousePhotoField
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import com.anfaro.courier.core.designsystem.components.rememberPagedReveal
import com.anfaro.courier.core.designsystem.components.PagedLoadMoreFooter
import com.anfaro.courier.core.designsystem.components.SkeletonRows
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import com.anfaro.courier.core.data.util.StagedPhotos
import com.anfaro.courier.core.designsystem.components.createCameraTempFile
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.CourierSearchField
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.theme.staggeredEnter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max

@Composable
fun GalleryRoute(
    onGalleryEditorOpen: (Boolean) -> Unit = {},
    onOpenCustomerProfile: (String) -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Browse hides the shell header via the root's overlay derivation;
    // the editor sub-screen reports here so the header stays hidden
    // while its own detail bar is shown.
    LaunchedEffect(state.showEditor) { onGalleryEditorOpen(state.showEditor) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onGalleryEditorOpen(false) }
    }

    BackHandler(enabled = state.showEditor && state.editingCustomerId == null) {
        viewModel.closeEditorHome()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.showEditor) {
            GalleryEditorScreen(
                state = state,
                onBack = viewModel::closeEditorHome,
                onQueryChange = viewModel::onQueryChange,
                onPhotoFilterChange = viewModel::setPhotoFilter,
                onOpenEditorFor = viewModel::openEditorFor,
            )
        } else {
            GalleryBrowseScreen(
                onBack = onClose,
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onGridColumnsChange = viewModel::setGridColumns,
                onOpenEditor = viewModel::openEditorHome,
                onOpenDetail = viewModel::openDetail,
            )
        }

        val notifyGallery = rememberCourierNotifier()
        LaunchedEffect(state.message) {
            val text = state.message
            if (!text.isNullOrBlank()) {
                notifyGallery(text)
                viewModel.dismissMessage()
            }
        }
    }

    GalleryDetailDialog(
        item = state.activeItem,
        show = state.activeItem != null,
        onClose = viewModel::closeDetail,
        onDeleteImage = viewModel::deleteActiveImage,
        onViewProfile = { customerId ->
            viewModel.closeDetail()
            onOpenCustomerProfile(customerId)
        },
    )

    GalleryEditorDialog(
        customerName = state.editingItem?.customer?.name.orEmpty(),
        draftPhotos = state.draftPhotos,
        show = state.editingCustomerId != null,
        isUploading = state.isUploading,
        isSaving = state.isSavingEditor,
        onClose = viewModel::closeEditorFor,
        onRemovePhoto = viewModel::removeDraftPhoto,
        onAddPhoto = viewModel::addDraftPhoto,
        onUploadError = viewModel::showMessage,
        onSave = viewModel::saveDraftPhotos,
    )
}

@Composable
private fun GalleryBrowseScreen(
    onBack: () -> Unit,
    state: GalleryUiState,
    onQueryChange: (String) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Full-bleed bar at the very top (like every other detail
        // screen); only the content below carries the screen padding.
        // Nesting the bar inside the padded column framed the whole
        // screen with background showing on the top/left/right edges.
        CourierDetailAppBar(
            title = stringResource(R.string.gallery_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.cd_gallery_back),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        GallerySearchField(
            value = state.query,
            onValueChange = onQueryChange,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val galleryReveal = rememberPagedReveal(resetKey = state.query)
            LazyVerticalGrid(
                columns = GridCells.Fixed(state.gridColumns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GalleryHeaderBlocks(
                        state = state,
                        onOpenEditor = onOpenEditor,
                        onGridColumnsChange = onGridColumnsChange,
                    )
                }
                when {
                    state.isLoading -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SkeletonRows(count = 3, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    state.analytics.total == 0 -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CourierCard(modifier = Modifier.fillMaxWidth()) {
                                EmptyState(
                                    title = stringResource(R.string.gallery_empty),
                                    body = "",
                                )
                            }
                        }
                    }
                    state.items.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CourierCard(modifier = Modifier.fillMaxWidth()) {
                                EmptyState(
                                    title = if (state.query.isBlank()) {
                                        stringResource(R.string.gallery_empty)
                                    } else {
                                        stringResource(R.string.gallery_no_matches)
                                    },
                                    body = "",
                                )
                            }
                        }
                    }
                    else -> {
                        itemsIndexed(state.items.take(galleryReveal.visibleCount), key = { _, item -> item.customer.id }) { index, item ->
                            GalleryCard(
                                modifier = Modifier.animateItem().staggeredEnter(index),
                                item = item,
                                onClick = { onOpenDetail(item.customer.id) },
                            )
                        }
                        if (galleryReveal.visibleCount < state.items.size) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                PagedLoadMoreFooter(hasMore = true, onLoadMore = galleryReveal::loadMore)
                            }
                        }
                    }
                }
            }
        }
    }
}
    }

@Composable
private fun GalleryHeaderBlocks(
    state: GalleryUiState,
    onOpenEditor: () -> Unit,
    onGridColumnsChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnalyticsCard(analytics = state.analytics)

        // Editor entry (tonal card row, matching Customers rows)
        CourierCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenEditor),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gallery_editor),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.gallery_editor_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.cd_gallery_open_editor),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.gallery_with_count, state.items.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.gallery_columns),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_large),
                    selected = state.gridColumns == 1,
                    onClick = { onGridColumnsChange(1) },
                )
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_medium),
                    selected = state.gridColumns == 2,
                    onClick = { onGridColumnsChange(2) },
                )
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_small),
                    selected = state.gridColumns == 3,
                    onClick = { onGridColumnsChange(3) },
                )
            }
        }
    }
}

@Composable
private fun AnalyticsCard(analytics: GalleryAnalytics) {
    // One segmented bar over CUSTOMERS (not photos): valid photo /
    // broken-link-only / no photo. The previous three-bar version read
    // as photo counts and buried the story under the broken segment.
    val segments = listOf(
        Triple(
            stringResource(R.string.gallery_with_photos),
            analytics.withPhotos,
            MaterialTheme.colorScheme.primary,
        ),
        Triple(
            stringResource(R.string.gallery_broken_urls),
            analytics.brokenUrls,
            MaterialTheme.colorScheme.error,
        ),
        Triple(
            stringResource(R.string.gallery_no_photos),
            analytics.noPhotos,
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        ),
    )
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.gallery_analytics_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                segments.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat())
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                segments.forEach { (label, count, color) ->
                    val percent = if (analytics.total > 0) count * 100 / analytics.total else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$count ($percent%)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridColumnChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun GallerySearchField(value: String, onValueChange: (String) -> Unit) {
    CourierSearchField(
        value = value,
        onValueChange = onValueChange,
        placeholder = stringResource(R.string.gallery_search_hint),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GalleryCard(
    modifier: Modifier = Modifier,
    item: GalleryCustomerItem,
    onClick: () -> Unit,
) {
    CourierCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(galleryAspectRatio(item.customer.id))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                GalleryImage(urls = item.photos, modifier = Modifier.fillMaxSize())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.customer.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.gallery_photo_count,
                            item.photos.size,
                            item.photos.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Loads the first URL that succeeds, falling back through [urls] on error
 * (mirrors the web GalleryImage behavior).
 */
@Composable
private fun GalleryImage(
    urls: List<String>,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var index by remember(urls) { mutableIntStateOf(0) }
    var failed by remember(urls) { mutableStateOf(false) }
    val currentUrl = urls.getOrNull(index)

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (currentUrl != null && !failed) {
            SubcomposeAsyncImage(
                model = currentUrl,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                },
                error = {
                    LaunchedEffect(currentUrl) {
                        if (index < urls.lastIndex) {
                            index++
                        } else {
                            failed = true
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                },
                success = {
                    SubcomposeAsyncImageContent()
                },
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GalleryDetailDialog(
    item: GalleryCustomerItem?,
    show: Boolean,
    onClose: () -> Unit,
    onDeleteImage: (String) -> Unit,
    onViewProfile: (String) -> Unit,
) {
    val context = LocalContext.current
    // Keep the last item composed through the sheet exit animation.
    var lastItem by remember { mutableStateOf(item) }
    if (item != null) lastItem = item
    val effective = item ?: lastItem ?: return
    val customer = effective.customer
    val photos = effective.photos
    var confirmDelete by remember(customer.id) { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val currentPhoto = photos.getOrNull(pagerState.currentPage.coerceIn(0, photos.lastIndex.coerceAtLeast(0)))

    val phoneDigits = customer.phoneNumber?.filter { it.isDigit() }.orEmpty()
    val latitude = customer.latitude?.trim().orEmpty()
    val longitude = customer.longitude?.trim().orEmpty()

    CourierModalBottomSheet(show = show, onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.gallery_photo_count,
                            photos.size,
                            photos.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_gallery_close),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large)
                    .background(Color.Black),
            ) {
                if (photos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val url = photos.getOrNull(page)
                        if (url != null) {
                            GalleryImage(
                                urls = listOf(url),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    if (photos.size > 1) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${photos.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (!customer.phoneNumber.isNullOrBlank()) {
                DetailField(
                    label = stringResource(R.string.gallery_call),
                    value = customer.phoneNumber.orEmpty(),
                )
            }
            if (customer.address.isNotBlank()) {
                DetailField(
                    label = stringResource(R.string.gallery_address),
                    value = customer.address,
                )
            }
            if (!customer.landmark.isNullOrBlank()) {
                DetailField(
                    label = stringResource(R.string.gallery_landmark),
                    value = customer.landmark.orEmpty(),
                )
            }
            if (!customer.notes.isNullOrBlank()) {
                DetailField(
                    label = stringResource(R.string.gallery_notes),
                    value = customer.notes.orEmpty(),
                )
            }

            Button(
                onClick = { onViewProfile(customer.id) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.gallery_view_profile))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (phoneDigits.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            openExternal(
                                context,
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneDigits")),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.gallery_call))
                    }
                    Button(
                        onClick = {
                            openExternal(
                                context,
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phoneDigits")),
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(stringResource(R.string.gallery_whatsapp))
                    }
                }
                if (latitude.isNotEmpty() && longitude.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            openExternal(
                                context,
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(
                                        "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude",
                                    ),
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.gallery_navigate))
                    }
                }
            }
            if (currentPhoto != null) {
                Button(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.gallery_delete_image))
                }
            }
        }
    }

    if (confirmDelete && currentPhoto != null) {
        val photoToDelete = currentPhoto
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.gallery_delete_confirm_title)) },
            text = { Text(stringResource(R.string.gallery_delete_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteImage(photoToDelete)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.gallery_delete_image),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.gallery_cancel))
                }
            },
        )
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun GalleryEditorScreen(
    state: GalleryUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPhotoFilterChange: (GalleryPhotoFilter) -> Unit,
    onOpenEditorFor: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CourierDetailAppBar(
            title = stringResource(R.string.gallery_editor_title),
            subtitle = stringResource(R.string.gallery_editor_page_subtitle),
            onBack = onBack,
            backContentDescription = stringResource(R.string.cd_gallery_back),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            GallerySearchField(value = state.query, onValueChange = onQueryChange)
        }

        // Photo-state filters: with ~1.5k customers the raw alphabetical
        // list is otherwise unusable for finding who needs photos.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                GalleryPhotoFilter.ALL to stringResource(R.string.gallery_filter_all),
                GalleryPhotoFilter.WITH_PHOTO to stringResource(R.string.gallery_filter_with),
                GalleryPhotoFilter.NO_PHOTO to stringResource(R.string.gallery_filter_no),
                GalleryPhotoFilter.BROKEN_ONLY to stringResource(R.string.gallery_filter_broken),
            ).forEach { (filter, label) ->
                FilterChip(
                    selected = state.photoFilter == filter,
                    onClick = { onPhotoFilterChange(filter) },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                )
            }
        }

        if (state.editorItems.isEmpty()) {
            CourierCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                EmptyState(
                    title = stringResource(R.string.gallery_no_matches),
                    body = "",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(state.editorItems, key = { _, item -> item.customer.id }) { index, item ->
                    val count = item.photos.size
                    CourierCard(
                        modifier = Modifier
                            .animateItem()
                            .staggeredEnter(index)
                            .fillMaxWidth()
                            .clickable { onOpenEditorFor(item.customer.id) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.photos.isNotEmpty()) {
                                    GalleryImage(
                                        urls = listOf(item.photos.first()),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.customer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.customer.address.isNotBlank()) {
                                    Text(
                                        text = item.customer.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (count > 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (count > 0) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.gallery_photo_count,
                                        count,
                                        count,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GalleryEditorDialog(
    customerName: String,
    draftPhotos: List<String>,
    show: Boolean,
    isUploading: Boolean,
    isSaving: Boolean,
    onClose: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onAddPhoto: (ByteArray, String, String, (Result<String>) -> Unit) -> Unit,
    onUploadError: (String) -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    val busy = isUploading || isSaving
    // Keep content composed through the sheet exit animation.
    var shownName by remember { mutableStateOf(customerName) }
    var shownDraft by remember { mutableStateOf(draftPhotos) }
    SideEffect {
        if (show) {
            shownName = customerName
            shownDraft = draftPhotos
        }
    }

    CourierModalBottomSheet(
        show = show,
        onDismissRequest = { if (!busy) onClose() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shownName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.gallery_editor_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onClose,
                    enabled = !busy,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_gallery_close),
                    )
                }
            }

            HousePhotoField(
                photos = shownDraft,
                photosLabel = stringResource(R.string.gallery_house_photos),
                emptyText = stringResource(R.string.gallery_empty),
                uploadingText = stringResource(R.string.gallery_uploading),
                fromGalleryText = stringResource(R.string.gallery_from_gallery),
                takePhotoText = stringResource(R.string.gallery_take_photo),
                removeContentDescription = stringResource(R.string.cd_gallery_remove_photo),
                uploadFailedText = stringResource(R.string.gallery_upload_failed),
                onAddPhoto = onAddPhoto,
                onRemovePhoto = onRemovePhoto,
                onUploadError = onUploadError,
                isUploading = isUploading,
                busy = isSaving,
                imageModelFor = { entry -> StagedPhotos.fileForEntry(context, entry) ?: entry },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onClose,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.gallery_cancel))
                }
                Button(
                    onClick = onSave,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.gallery_save))
                    }
                }
            }
        }
    }
}

private fun openExternal(context: Context, intent: Intent) {
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
