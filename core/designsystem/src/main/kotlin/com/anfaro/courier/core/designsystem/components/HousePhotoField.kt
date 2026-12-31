package com.anfaro.courier.core.designsystem.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared house-photo picker/editor field: thumbnail grid (remote URLs and
 * locally staged files), remove badges, and gallery/camera add buttons.
 *
 * [onAddPhoto] receives the compressed bytes and should stage or upload
 * them per the caller (cache-first staging returns a draft entry via the
 * callback result string, which the caller appends to its draft list).
 * [imageModelFor] maps a draft entry (URL or staged entry) to a Coil model.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HousePhotoField(
    photos: List<String>,
    photosLabel: String,
    emptyText: String,
    uploadingText: String,
    fromGalleryText: String,
    takePhotoText: String,
    removeContentDescription: String,
    uploadFailedText: String,
    onAddPhoto: (ByteArray, String, String, (Result<String>) -> Unit) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onUploadError: (String) -> Unit,
    modifier: Modifier = Modifier,
    isUploading: Boolean = false,
    busy: Boolean = false,
    maxPhotos: Int = 12,
    imageModelFor: (String) -> Any = { it },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    val atCap = photos.size >= maxPhotos
    val buttonsEnabled = !isUploading && !busy && !atCap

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
                    onAddPhoto(bytes, filename, "image/jpeg") { result ->
                        result.onFailure { error ->
                            onUploadError(error.message ?: uploadFailedText)
                        }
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = photosLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (photos.isNotEmpty()) {
                Text(
                    text = "${photos.size}/$maxPhotos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (photos.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.forEach { entry ->
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        AsyncImage(
                            model = imageModelFor(entry),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            placeholder = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                            error = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.ImageNotSupported),
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(24.dp),
                            shape = CircleShape,
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                            contentColor = androidx.compose.ui.graphics.Color.White,
                        ) {
                            IconButton(
                                onClick = { onRemovePhoto(entry) },
                                enabled = !isUploading && !busy,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = removeContentDescription,
                                    modifier = Modifier.size(14.dp),
                                )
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
                    text = uploadingText,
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
                enabled = buttonsEnabled,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(fromGalleryText)
            }
            OutlinedButton(
                onClick = { launchCamera() },
                enabled = buttonsEnabled,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(takePhotoText)
            }
        }
    }
}
