package com.anfaro.courier.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.CourierTextField
import com.anfaro.courier.core.designsystem.components.CourierSpacing
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.components.StatusPill
import com.anfaro.courier.core.designsystem.theme.LocalCourierThemeState
import androidx.compose.ui.platform.LocalContext
import com.anfaro.courier.core.designsystem.theme.AppLanguage
import com.anfaro.courier.core.designsystem.theme.ColorPalette
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.core.designsystem.theme.ThemeMode
import java.time.Instant
import java.util.Locale
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    SettingsScreen(
        modifier = modifier,
        state = state,
        onNameChange = viewModel::onNameChange,
        onRateChange = viewModel::onRateChange,
        onTargetSystemChange = viewModel::onTargetSystemChange,
        onGetGeocodeChange = viewModel::onGetGeocodeChange,
        onTestConnection = viewModel::testConnection,
        onSaveProfile = viewModel::saveProfile,
        onSyncNow = viewModel::syncNow,
        onFullResync = viewModel::fullResync,
        updateState = updateState,
        onCheckForUpdates = updateViewModel::checkManually,
        onDownloadUpdate = updateViewModel::downloadAndInstall,
        onDismissUpdate = { tag -> updateViewModel.dismiss(tag) },
        onRemoveCachedUpdate = updateViewModel::removeCachedUpdate,
    )

    val notifySettings = rememberCourierNotifier()
    LaunchedEffect(message) {
        val text = message
        if (!text.isNullOrBlank()) {
            notifySettings(text)
            viewModel.dismissMessage()
        }
    }
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onNameChange: (String) -> Unit,
    onRateChange: (String) -> Unit,
    onTargetSystemChange: (Boolean) -> Unit,
    onGetGeocodeChange: (Boolean) -> Unit,
    onSaveProfile: () -> Unit,
    onSyncNow: () -> Unit,
    onTestConnection: () -> Unit = {},
    onFullResync: () -> Unit,
    updateState: UpdateUiState = UpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onDismissUpdate: (String) -> Unit = {},
    onRemoveCachedUpdate: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var confirmFullResync by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val lastSyncText = remember(state.lastSyncAt, locale) {
        state.lastSyncAt?.let { millis ->
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", locale))
        }
    } ?: stringResource(R.string.settings_never)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(title = stringResource(R.string.settings_section_profile))
        }
        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CourierSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            shadowElevation = 1.dp,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.name.firstOrNull()?.uppercase()
                                        ?: state.email.firstOrNull()?.uppercase()
                                        ?: "?",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = state.name.ifBlank { state.email },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            StatusPill(
                                text = (if (state.role == "superadmin") {
                                    stringResource(R.string.settings_role_admin)
                                } else {
                                    state.role.ifBlank { stringResource(R.string.settings_role_courier) }
                                }).uppercase(),
                                containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    CourierTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        label = stringResource(R.string.settings_name),
                    )
                    CourierTextField(
                        value = state.rate,
                        onValueChange = onRateChange,
                        label = stringResource(R.string.settings_rate),
                        prefix = "Rp",
                        keyboardType = KeyboardType.Number,
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_target_system),
                        icon = Icons.Outlined.MyLocation,
                        checked = state.targetSystem,
                        onCheckedChange = onTargetSystemChange,
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_get_geocode),
                        icon = Icons.Outlined.Place,
                        checked = state.getGeocode,
                        onCheckedChange = onGetGeocodeChange,
                    )
                    val formError = state.formError
                    if (!formError.isNullOrBlank()) {
                        Text(
                            text = formError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = onSaveProfile,
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.settings_save))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_appearance))
        }
        item {
            AppearanceCard()
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_updates))
        }
        item {
            UpdatesCard(
                state = updateState,
                onCheck = onCheckForUpdates,
                onDownload = onDownloadUpdate,
                onDismiss = onDismissUpdate,
                onRemoveCached = onRemoveCachedUpdate,
            )
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_sync))
        }
        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CourierSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabeledValue(
                        label = stringResource(R.string.settings_pending),
                        value = formatSettingsCount(state.pendingCount.toLong()),
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_issues_count),
                        value = formatSettingsCount(state.issueCount.toLong()),
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_last_sync),
                        value = lastSyncText,
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_cursor),
                        value = state.cursor?.let { formatSettingsCount(it) } ?: "—",
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_server),
                        value = state.serverBaseUrl.ifBlank { "—" },
                    )

                    val syncState = state.syncState
                    if (syncState.isSyncing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        val phaseText = when (syncState.phase) {
                            com.anfaro.courier.core.data.sync.SyncPhase.REPAIR ->
                                stringResource(R.string.settings_sync_phase_repair)
                            com.anfaro.courier.core.data.sync.SyncPhase.PHOTO_UPLOAD ->
                                stringResource(R.string.settings_sync_phase_photos)
                            com.anfaro.courier.core.data.sync.SyncPhase.PUSH ->
                                stringResource(R.string.settings_sync_phase_push)
                            com.anfaro.courier.core.data.sync.SyncPhase.PULL ->
                                stringResource(R.string.settings_sync_phase_pull)
                            com.anfaro.courier.core.data.sync.SyncPhase.IDLE -> null
                        }
                        if (phaseText != null) {
                            Text(
                                text = phaseText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val summary = syncState.lastSummary
                    if (summary != null) {
                        Text(
                            text = stringResource(
                                R.string.settings_last_result,
                                summary.pushed,
                                summary.pulled,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val syncError = syncState.error
                    if (!syncError.isNullOrBlank()) {
                        Text(
                            text = when (syncError) {
                                com.anfaro.courier.core.data.repository.SyncRepository.SYNC_TIMEOUT_ERROR ->
                                    stringResource(R.string.settings_sync_timeout)
                                com.anfaro.courier.core.data.repository.SyncRepository.SYNC_DNS_ERROR ->
                                    stringResource(R.string.settings_sync_dns)
                                else -> syncError
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    ConnectionTestSection(state = state, onTest = onTestConnection)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !syncState.isSyncing,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_sync_now))
                        }
                        OutlinedButton(
                            onClick = { confirmFullResync = true },
                            enabled = !syncState.isSyncing,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_full_resync))
                        }
                    }

                    HorizontalDivider()
                    PendingBreakdown(state = state)
                }
            }
        }

        if (state.issues.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.settings_section_issues),
                    trailing = {
                        Text(
                            text = formatSettingsCount(state.issues.size.toLong()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
            item {
                CourierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CourierSpacing.lg),
                    ) {
                        state.issues.forEachIndexed { index, issue ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(start = 48.dp),
                                )
                            }
                            IssueRow(issue = issue, label = state.issueLabels[issue.id])
                        }
                    }
                }
            }
        }
    }

    if (confirmFullResync) {
        AlertDialog(
            onDismissRequest = { confirmFullResync = false },
            title = { Text(stringResource(R.string.settings_full_resync_title)) },
            text = { Text(stringResource(R.string.settings_full_resync_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmFullResync = false
                        onFullResync()
                    },
                ) {
                    Text(stringResource(R.string.settings_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFullResync = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

private fun formatSettingsCount(value: Long): String =
    java.text.NumberFormat.getNumberInstance(Locale.getDefault()).format(value)

@Composable
private fun LabeledValue(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IssueRow(issue: OutboxMutationEntity, label: String? = null) {
    val lastError = issue.lastError
    val displayError = when {
        issue.type == "photo.upload" && (lastError?.contains("timeout", ignoreCase = true) == true || lastError?.contains("timed out", ignoreCase = true) == true) ->
            stringResource(R.string.settings_photo_timeout)
        issue.type == "photo.upload" && issue.status == "FAILED" ->
            stringResource(R.string.settings_photo_failed)
        else -> lastError
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SyncProblem,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = issue.type,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = issue.entityId,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!displayError.isNullOrBlank()) {
                Text(
                    text = displayError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.settings_issue_attempts, issue.attempts),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPill(
            text = issue.status.uppercase(),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun ConnectionTestSection(state: SettingsUiState, onTest: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onTest,
                enabled = !state.connectionTesting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.weight(1f),
            ) {
                if (state.connectionTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Wifi,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_test_connection))
            }
        }
        val result = state.connectionResult
        if (result != null) {
            val ok = result.stage == com.anfaro.courier.core.network.ConnectionStage.OK
            val stageLabel = stringResource(
                when (result.stage) {
                    com.anfaro.courier.core.network.ConnectionStage.OK -> R.string.settings_conn_ok
                    com.anfaro.courier.core.network.ConnectionStage.DNS -> R.string.settings_conn_dns
                    com.anfaro.courier.core.network.ConnectionStage.CONNECT -> R.string.settings_conn_connect
                    com.anfaro.courier.core.network.ConnectionStage.TLS -> R.string.settings_conn_tls
                    com.anfaro.courier.core.network.ConnectionStage.READ -> R.string.settings_conn_read
                    com.anfaro.courier.core.network.ConnectionStage.HTTP -> R.string.settings_conn_http
                },
            )
            Text(
                text = stageLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
            Text(
                text = result.url,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.addresses.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.settings_conn_addresses, result.addresses.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(
                    R.string.settings_conn_elapsed,
                    result.elapsedMs,
                    result.addresses.size,
                ) + if (result.hasIpv6) " · IPv6" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result.httpStatus?.let { status ->
                Text(
                    text = "HTTP $status",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.detail?.let { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun PendingBreakdown(state: SettingsUiState) {
    // Merge raw types into friendly categories.
    val merged = remember(state.pendingByType) {
        val byLabel = linkedMapOf<String, Int>()
        // Labels resolved below in composition; group by category key here.
        state.pendingByType.forEach { row ->
            val key = pendingCategoryKey(row.type)
            byLabel[key] = (byLabel[key] ?: 0) + row.count
        }
        byLabel.entries.sortedByDescending { it.value }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.settings_pending_list, state.pendingCount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        if (merged.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_pending_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val maxCount = merged.first().value.coerceAtLeast(1)
            merged.forEach { (category, count) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = pendingCategoryLabel(category),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(count.toFloat() / maxCount.toFloat())
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.widthIn(min = 24.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        // Resolved per-item labels so each pending change is identifiable
        // (customer · status · session date · packages), not just a count.
        state.pendingLabels.take(6).forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (state.pendingLabels.size > 6) {
            Text(
                text = "\u2026 +${state.pendingLabels.size - 6}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun pendingCategoryKey(type: String): String = when {
    type.startsWith("photo.") -> "photo"
    type.startsWith("customer_visit") -> "visit"
    type.startsWith("session_delivery") || type.startsWith("incoming") -> "delivery"
    type.startsWith("customer") -> "customer"
    type.startsWith("session") -> "session"
    type.startsWith("cluster") -> "cluster"
    type.startsWith("saved_route") -> "saved_route"
    type.startsWith("profile") || type.startsWith("settings") -> "settings"
    else -> type
}

@Composable
private fun pendingCategoryLabel(category: String): String {
    val resId = when (category) {
        "photo" -> R.string.settings_pending_photo
        "visit" -> R.string.settings_pending_visit
        "delivery" -> R.string.settings_pending_delivery
        "customer" -> R.string.settings_pending_customer
        "session" -> R.string.settings_pending_session
        "cluster" -> R.string.settings_pending_cluster
        "saved_route" -> R.string.settings_pending_saved_route
        "settings" -> R.string.settings_pending_settings
        else -> return category
    }
    return stringResource(resId)
}

@Composable
private fun UpdatesCard(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onDismiss: (String) -> Unit,
    onRemoveCached: () -> Unit = {},
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_updates_current, state.currentVersion.ifBlank { "—" }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isDebugBuild) {
                Text(
                    text = stringResource(R.string.settings_updates_debug),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val available = state.available
                when {
                    state.isChecking -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.settings_updates_checking),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    available != null -> {
                        Text(
                            text = stringResource(R.string.settings_updates_available, available.version),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        available.notes?.let { notes ->
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { state.downloadProgress ?: 0f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = stringResource(R.string.settings_updates_downloading) +
                                        state.downloadProgress?.let { " ${(it * 100).toInt()}%" }.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onDownload) {
                                    Text(stringResource(R.string.settings_updates_download))
                                }
                                TextButton(onClick = { onDismiss(available.tag) }) {
                                    Text(stringResource(R.string.settings_cancel))
                                }
                            }
                        }
                    }
                    state.isUpToDate -> Text(
                        text = stringResource(R.string.settings_updates_up_to_date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Unit
                }
                state.error?.let { error ->
                    Text(
                        text = stringResource(R.string.settings_updates_failed, error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.cachedBytes > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.settings_updates_cached,
                                "%.1f MB".format(state.cachedBytes / 1_000_000.0),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onRemoveCached) {
                            Text(stringResource(R.string.settings_updates_remove))
                        }
                    }
                }
                Button(
                    onClick = onCheck,
                    enabled = !state.isChecking && !state.isDownloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_updates_check))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard() {
    val themeState = LocalCourierThemeState.current
    val activityContext = LocalContext.current
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CourierSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_dynamic_color),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.settings_dynamic_color_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = themeState.dynamicColor,
                    onCheckedChange = { themeState.updateDynamicColor(it) },
                )
            }

            Text(
                text = stringResource(R.string.settings_theme_style),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf(
                    ThemeMode.LIGHT to stringResource(R.string.settings_mode_light),
                    ThemeMode.DARK to stringResource(R.string.settings_mode_dark),
                    ThemeMode.SYSTEM to stringResource(R.string.settings_mode_system),
                )
                modes.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = modes.size,
                        ),
                        onClick = { themeState.updateMode(mode) },
                        selected = themeState.mode == mode,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label)
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val languages = listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                    AppLanguage.ENGLISH to stringResource(R.string.settings_language_english),
                    AppLanguage.INDONESIAN to stringResource(R.string.settings_language_indonesian),
                )
                languages.forEachIndexed { index, (language, label) ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = languages.size,
                        ),
                        onClick = {
                            if (themeState.language != language) {
                                themeState.updateLanguage(language)
                                (activityContext as? android.app.Activity)?.recreate()
                            }
                        },
                        selected = themeState.language == language,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label)
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_text_size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val scales = listOf(1.0f to "100%", 1.15f to "115%", 1.3f to "130%")
                scales.forEachIndexed { index, (scale, label) ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = scales.size,
                        ),
                        onClick = { themeState.updateFontScale(scale) },
                        selected = kotlin.math.abs(themeState.fontScale - scale) < 0.01f,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label)
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_color_palette),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ColorPalette.entries.forEach { palette ->
                    PaletteOption(
                        palette = palette,
                        selected = themeState.palette == palette,
                        onClick = {
                            themeState.updatePalette(palette)
                            // A chosen palette takes over from wallpaper colors.
                            themeState.updateDynamicColor(false)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (themeState.dynamicColor) {
                Text(
                    text = stringResource(R.string.settings_palette_dynamic_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PalettePreview(palette = themeState.palette)
        }
    }
}


@Composable
private fun PalettePreview(palette: ColorPalette) {
    val dark = LocalCourierTokens.current.dark
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = palette.primaryContainerFor(dark),
        contentColor = palette.onPrimaryContainerFor(dark),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(CourierSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CourierSpacing.md),
        ) {
            Text(
                text = "Aa",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryFor(dark),
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(CourierSpacing.sm),
            ) {
                PalettePreviewChip(
                    label = stringResource(R.string.settings_color_primary),
                    container = palette.primaryFor(dark),
                    content = palette.onPrimaryFor(dark),
                )
                PalettePreviewChip(
                    label = stringResource(R.string.settings_color_secondary),
                    container = palette.secondaryContainerFor(dark),
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                PalettePreviewChip(
                    label = stringResource(R.string.settings_color_tertiary),
                    container = palette.tertiaryContainerFor(dark),
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

@Composable
private fun PalettePreviewChip(
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
) {
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PaletteOption(
    palette: ColorPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalCourierTokens.current.dark
    val label = stringResource(
        when (palette) {
            ColorPalette.BLUE -> R.string.settings_palette_blue
            ColorPalette.VIOLET -> R.string.settings_palette_violet
            ColorPalette.TEAL -> R.string.settings_palette_teal
            ColorPalette.AMBER -> R.string.settings_palette_amber
            ColorPalette.ROSE -> R.string.settings_palette_rose
        },
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = palette.primaryFor(dark),
            contentColor = palette.onPrimaryFor(dark),
            border = BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Text(
                        text = "\u2713",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf(palette.secondaryFor(dark), palette.tertiaryFor(dark)).forEach { dot ->
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(dot),
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
