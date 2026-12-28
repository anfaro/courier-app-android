package com.anfaro.courier.feature.admin

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.ui.graphics.vector.ImageVector

/** Bottom-bar destinations shown while the app is in Admin mode. */
enum class AdminTab(
    val labelRes: Int,
    val icon: ImageVector,
) {
    Overview(R.string.admin_tab_overview, Icons.Outlined.Dashboard),
    Users(R.string.admin_tab_users, Icons.Outlined.Groups),
    Database(R.string.admin_tab_database, Icons.Outlined.Storage),
    Logs(R.string.admin_tab_logs, Icons.Outlined.ListAlt),
    Data(R.string.admin_tab_data, Icons.Outlined.Backup),
}
