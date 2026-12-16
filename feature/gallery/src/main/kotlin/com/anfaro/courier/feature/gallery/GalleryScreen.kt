package com.anfaro.courier.feature.gallery

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.anfaro.courier.core.designsystem.components.CourierCard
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
    onOpenCustomerProfile: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.showEditor && state.editingCustomerId == null) {
        viewModel.closeEditorHome()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.showEditor) {
            GalleryEditorScreen(
                state = state,
                onBack = viewModel::closeEditorHome,
                onQueryChange = viewModel::onQueryChange,
                onOpenEditorFor = viewModel::openEditorFor,
            )
        } else {
            GalleryBrowseScreen(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onGridColumnsChange = viewModel::setGridColumns,
                onOpenEditor = viewModel::openEditorHome,
                onOpenDetail = viewModel::openDetail,
            )
        }

        state.message?.let { message ->
            LaunchedEffect(message) {
                kotlinx.coroutines.delay(3_500L)
                viewModel.dismissMessage()
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }

    state.activeItem?.let { item ->
        key(item.customer.id) {
            GalleryDetailDialog(
                item = item,
                onClose = viewModel::closeDetail,
                onDeleteImage = viewModel::deleteActiveImage,
                onViewProfile = { customerId ->
                    viewModel.closeDetail()
                    onOpenCustomerProfile(customerId)
                },
            )
        }
    }

    if (state.editingCustomerId != null) {
        val editing = state.editingItem
        GalleryEditorDialog(
            customerName = editing?.customer?.name.orEmpty(),
            draftPhotos = state.draftPhotos,
            isUploading = state.isUploading,
            isSaving = state.isSavingEditor,
            onClose = viewModel::closeEditorFor,
            onRemovePhoto = viewModel::removeDraftPhoto,
            onAddPhoto = viewModel::addDraftPhoto,
            onUploadError = viewModel::showMessage,
            onSave = viewModel::saveDraftPhotos,
        )
    }
}

@Composable
private fun GalleryBrowseScreen(
    state: GalleryUiState,
    onQueryChange: (String) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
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
                        itemsIndexed(state.items, key = { _, item -> item.customer.id }) { index, item ->
                            GalleryCard(
                                modifier = Modifier.animateItem().staggeredEnter(index),
                                item = item,
                                onClick = { onOpenDetail(item.customer.id) },
                            )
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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.gallery_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnalyticsCard(analytics = state.analytics)

        // Editor entry
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenEditor),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                    contentColor = MaterialTheme.colorScheme.onPrimary,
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
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.cd_gallery_open_editor),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.gallery_items, state.items.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_small),
                    selected = state.gridColumns == 3,
                    onClick = { onGridColumnsChange(3) },
                )
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_medium),
                    selected = state.gridColumns == 2,
                    onClick = { onGridColumnsChange(2) },
                )
                GridColumnChip(
                    label = stringResource(R.string.gallery_grid_large),
                    selected = state.gridColumns == 1,
                    onClick = { onGridColumnsChange(1) },
                )
            }
        }
    }
}

@Composable
private fun AnalyticsCard(analytics: GalleryAnalytics) {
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
            AnalyticsRow(
                label = stringResource(R.string.gallery_with_photos),
                count = analytics.withPhotos,
                total = analytics.total,
                progressColor = MaterialTheme.colorScheme.primary,
            )
            AnalyticsRow(
                label = stringResource(R.string.gallery_broken_urls),
                count = analytics.brokenUrls,
                total = analytics.total,
                progressColor = MaterialTheme.colorScheme.error,
            )
            AnalyticsRow(
                label = stringResource(R.string.gallery_no_photos),
                count = analytics.noPhotos,
                total = analytics.total,
                progressColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
        }
    }
}

@Composable
private fun AnalyticsRow(label: String, count: Int, total: Int, progressColor: Color) {
    val percent = if (total > 0) (count * 100 / total) else 0
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$count ($percent%)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = progressColor,
        )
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun GallerySearchField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        placeholder = { Text(stringResource(R.string.gallery_search_hint)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_gallery_search),
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_gallery_clear_search),
                    )
                }
            }
        },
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
                        text = item.photos.size.toString(),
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
private fun GalleryImage(urls: List<String>, modifier: Modifier = Modifier) {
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
                contentScale = ContentScale.Crop,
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

@Composable
private fun GalleryDetailDialog(
    item: GalleryCustomerItem,
    onClose: () -> Unit,
    onDeleteImage: (String) -> Unit,
    onViewProfile: (String) -> Unit,
) {
    val context = LocalContext.current
    val customer = item.customer
    val photos = item.photos
    var confirmDelete by remember(item.customer.id) { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val currentPhoto = photos.getOrNull(pagerState.currentPage.coerceIn(0, photos.lastIndex.coerceAtLeast(0)))

    val phoneDigits = customer.phoneNumber?.filter { it.isDigit() }.orEmpty()
    val latitude = customer.latitude?.trim().orEmpty()
    val longitude = customer.longitude?.trim().orEmpty()

    Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.inverseSurface),
                ) {
                    if (photos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f),
                        ) { page ->
                            val url = photos.getOrNull(page)
                            if (url != null) {
                                GalleryImage(urls = listOf(url), modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (currentPhoto != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                                contentColor = MaterialTheme.colorScheme.onError,
                            ) {
                                IconButton(onClick = { confirmDelete = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.cd_gallery_delete_image),
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.surface,
                        ) {
                            IconButton(onClick = onClose) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_gallery_close),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.gallery_photo_count, photos.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!customer.phoneNumber.isNullOrBlank()) {
                        DetailField(
                            label = stringResource(R.string.gallery_call),
                            value = customer.phoneNumber.orEmpty(),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.gallery_no_phone),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
    onOpenEditorFor: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_gallery_back),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gallery_editor_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.gallery_editor_page_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        GallerySearchField(value = state.query, onValueChange = onQueryChange)

        if (state.editorItems.isEmpty()) {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                EmptyState(
                    title = stringResource(R.string.gallery_no_matches),
                    body = "",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(state.editorItems, key = { _, item -> item.customer.id }) { index, item ->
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
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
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
                            Column(modifier = Modifier.weight(1f)) {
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
                                Text(
                                    text = stringResource(R.string.gallery_photo_count, item.photos.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryEditorDialog(
    customerName: String,
    draftPhotos: List<String>,
    isUploading: Boolean,
    isSaving: Boolean,
    onClose: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onAddPhoto: (ByteArray, String, String, (Result<String>) -> Unit) -> Unit,
    onUploadError: (String) -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    val uploadFailedText = stringResource(R.string.gallery_upload_failed)

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                for (uri in uris) {
                    val compressed = withContext(Dispatchers.IO) {
                        compressImage(context, uri)
                    }
                    if (compressed == null) {
                        onUploadError(uploadFailedText)
                        continue
                    }
                    val (bytes, filename) = compressed
                    val result = suspendCancellableCoroutine { continuation ->
                        onAddPhoto(bytes, filename, "image/jpeg") { uploadResult ->
                            if (continuation.isActive) continuation.resume(uploadResult)
                        }
                    }
                    result.onFailure { error ->
                        onUploadError(error.message ?: uploadFailedText)
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null && file.exists()) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    compressImage(context, Uri.fromFile(file))
                }
                file.delete()
                if (compressed == null) {
                    onUploadError(uploadFailedText)
                } else {
                    val (bytes, filename) = compressed
                    onAddPhoto(bytes, filename, "image/jpeg") { result ->
                        result.onFailure { error ->
                            onUploadError(error.message ?: uploadFailedText)
                        }
                    }
                }
            }
        } else {
            file?.delete()
        }
    }

    fun launchCamera() {
        val file = createCameraTempFile(context)
        pendingCameraFile = file
        val uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        }.getOrNull()
        if (uri == null) {
            pendingCameraFile = null
            onUploadError(uploadFailedText)
            return
        }
        runCatching { cameraLauncher.launch(uri) }.onFailure {
            pendingCameraFile = null
            onUploadError(it.message ?: uploadFailedText)
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isUploading && !isSaving) onClose()
        },
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = customerName,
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
                        enabled = !isUploading && !isSaving,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_gallery_close),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.gallery_house_photos),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (draftPhotos.isEmpty()) {
                    Text(
                        text = stringResource(R.string.gallery_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        draftPhotos.forEach { url ->
                            key(url) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    GalleryImage(urls = listOf(url), modifier = Modifier.fillMaxSize())
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(26.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                    ) {
                                        IconButton(
                                            onClick = { onRemovePhoto(url) },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.cd_gallery_remove_photo),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isUploading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.gallery_uploading),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        enabled = !isUploading && !isSaving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.gallery_from_gallery))
                    }
                    OutlinedButton(
                        onClick = { launchCamera() },
                        enabled = !isUploading && !isSaving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.gallery_take_photo))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        enabled = !isUploading && !isSaving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.gallery_cancel))
                    }
                    Button(
                        onClick = onSave,
                        enabled = !isUploading && !isSaving,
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
}

private fun openExternal(context: Context, intent: Intent) {
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun createCameraTempFile(context: Context): File {
    val dir = File(context.cacheDir, "photos").apply { mkdirs() }
    return File(dir, "house_${System.currentTimeMillis()}.jpg")
}

private const val MAX_IMAGE_DIMENSION = 1600

/** Decodes, rotates (EXIF), downscales to [MAX_IMAGE_DIMENSION], and JPEG-compresses an image. */
private fun compressImage(context: Context, uri: Uri): Pair<ByteArray, String>? {
    val resolver = context.contentResolver
    return try {
        val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
            val exif = runCatching { ExifInterface(stream) }.getOrNull()
            when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        var width = bounds.outWidth
        var height = bounds.outHeight
        while (max(width, height) > MAX_IMAGE_DIMENSION * 2) {
            sampleSize *= 2
            width /= 2
            height /= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        var bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            bitmap = rotated
        }

        val longest = max(bitmap.width, bitmap.height)
        if (longest > MAX_IMAGE_DIMENSION) {
            val scale = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }

        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
        bitmap.recycle()
        val bytes = output.toByteArray()
        if (bytes.isEmpty()) null else bytes to "house_${System.currentTimeMillis()}.jpg"
    } catch (_: Exception) {
        null
    }
}
