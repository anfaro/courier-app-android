package com.anfaro.courier.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Where a house photo actually lives, derived from its stored URL. */
enum class PhotoSource(val icon: ImageVector) {
    /** Staged on-device file (`local:` draft, file/content URI, bare path). */
    LOCAL(Icons.Outlined.Smartphone),
    /** Cloudflare R2 public object storage. */
    CLOUD_R2(Icons.Outlined.Cloud),
    /** imgBB hosted image. */
    CLOUD_IMGBB(Icons.Outlined.Public),
    /** Any other remote http(s) URL. */
    REMOTE(Icons.Outlined.Link),
}

fun photoSourceOf(url: String): PhotoSource {
    val u = url.trim().lowercase()
    return when {
        u.startsWith("local:") || u.startsWith("file://") ||
            u.startsWith("content://") || u.startsWith("/") -> PhotoSource.LOCAL
        u.contains("r2.dev") || u.contains(".r2.") ||
            u.contains("r2.cloudflarestorage") -> PhotoSource.CLOUD_R2
        u.contains("iimg") || u.contains("imgbb") -> PhotoSource.CLOUD_IMGBB
        else -> PhotoSource.REMOTE
    }
}

/**
 * Small pill tag (typically overlaid top-right on a photo) naming the
 * photo's source; the caller supplies the localized [label].
 */
@Composable
fun PhotoSourceBadge(
    source: PhotoSource,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.CircleShape,
        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            androidx.compose.material3.Icon(
                imageVector = source.icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
    }
}
