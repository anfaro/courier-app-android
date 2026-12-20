package com.anfaro.courier.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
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
    /** imgBB hosted image (i.ibb.co / imgbb.com). */
    CLOUD_IMGBB(Icons.Outlined.Public),
    /** Former iimg.live host (subdomain now defunct; URLs no longer resolve). */
    CLOUD_IIMG(Icons.Outlined.CloudOff),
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
        u.contains("iimg.live") -> PhotoSource.CLOUD_IIMG
        u.contains("ibb.co") || u.contains("imgbb") -> PhotoSource.CLOUD_IMGBB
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
    // inverseSurface/inverseOnSurface flip with the theme, so the chip
    // stays high-contrast over arbitrary photos in light AND dark mode
    // (plain surface/scrim pairs go dark-on-dark in dark mode).
    Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            androidx.compose.material3.Icon(
                imageVector = source.icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
    }
}
