package com.anfaro.courier.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.theme.LocalCourierThemeState
import com.anfaro.courier.core.designsystem.theme.ThemeMode
import com.anfaro.courier.core.designsystem.theme.ThemeStyle
import com.anfaro.courier.core.designsystem.theme.tokensFor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    SettingsScreen(
        modifier = modifier,
        state = state,
        onNameChange = viewModel::onNameChange,
        onRateChange = viewModel::onRateChange,
        onTargetSystemChange = viewModel::onTargetSystemChange,
        onGetGeocodeChange = viewModel::onGetGeocodeChange,
        onSaveProfile = viewModel::saveProfile,
        onSyncNow = viewModel::syncNow,
        onFullResync = viewModel::fullResync,
    )

    message?.let { text ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMessage,
            title = { Text(text) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissMessage) {
                    Text(stringResource(R.string.settings_ok))
                }
            },
        )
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
    onFullResync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmFullResync by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val lastSyncText = remember(state.lastSyncAt, locale) {
        state.lastSyncAt?.let { millis ->
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", locale))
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_name)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    OutlinedTextField(
                        value = state.rate,
                        onValueChange = onRateChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_rate)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_target_system),
                        checked = state.targetSystem,
                        onCheckedChange = onTargetSystemChange,
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_get_geocode),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = onSaveProfile,
                            enabled = !state.isSaving,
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
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_account))
        }
        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LabeledValue(
                        label = stringResource(R.string.settings_email),
                        value = state.email.ifBlank { "—" },
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_role),
                        value = when (state.role) {
                            "superadmin" -> stringResource(R.string.settings_role_admin)
                            "courier", "" -> stringResource(R.string.settings_role_courier)
                            else -> state.role
                        },
                    )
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
            SectionHeader(title = stringResource(R.string.settings_section_sync))
        }
        item {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabeledValue(
                        label = stringResource(R.string.settings_pending),
                        value = state.pendingCount.toString(),
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_issues_count),
                        value = state.issueCount.toString(),
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_last_sync),
                        value = lastSyncText,
                    )
                    LabeledValue(
                        label = stringResource(R.string.settings_cursor),
                        value = state.cursor?.toString() ?: "—",
                    )

                    val syncState = state.syncState
                    if (syncState.isSyncing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                            text = syncError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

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
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_full_resync))
                        }
                    }
                }
            }
        }

        if (state.issues.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.settings_section_issues))
            }
            items(state.issues, key = { it.id }) { issue ->
                IssueCard(issue = issue)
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
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        )
    }
}

@Composable
private fun IssueCard(issue: OutboxMutationEntity) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = issue.type,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = issue.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = issue.entityId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val lastError = issue.lastError
            if (!lastError.isNullOrBlank()) {
                Text(
                    text = lastError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.settings_issue_attempts, issue.attempts),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppearanceCard() {
    val themeState = LocalCourierThemeState.current
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeStyleOption(
                    style = ThemeStyle.MD3,
                    label = stringResource(R.string.settings_style_md3),
                    desc = stringResource(R.string.settings_style_md3_desc),
                    selected = themeState.style == ThemeStyle.MD3,
                    onClick = { themeState.updateStyle(ThemeStyle.MD3) },
                    modifier = Modifier.weight(1f),
                )
                ThemeStyleOption(
                    style = ThemeStyle.CLAY,
                    label = stringResource(R.string.settings_style_clay),
                    desc = stringResource(R.string.settings_style_clay_desc),
                    selected = themeState.style == ThemeStyle.CLAY,
                    onClick = { themeState.updateStyle(ThemeStyle.CLAY) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeStyleOption(
                    style = ThemeStyle.NEU,
                    label = stringResource(R.string.settings_style_neu),
                    desc = stringResource(R.string.settings_style_neu_desc),
                    selected = themeState.style == ThemeStyle.NEU,
                    onClick = { themeState.updateStyle(ThemeStyle.NEU) },
                    modifier = Modifier.weight(1f),
                )
                ThemeStyleOption(
                    style = ThemeStyle.CLI,
                    label = stringResource(R.string.settings_style_cli),
                    desc = stringResource(R.string.settings_style_cli_desc),
                    selected = themeState.style == ThemeStyle.CLI,
                    onClick = { themeState.updateStyle(ThemeStyle.CLI) },
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ThemeModeOption(
                        label = stringResource(R.string.settings_mode_light),
                        selected = themeState.mode == ThemeMode.LIGHT,
                        onClick = { themeState.updateMode(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeModeOption(
                        label = stringResource(R.string.settings_mode_dark),
                        selected = themeState.mode == ThemeMode.DARK,
                        onClick = { themeState.updateMode(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeModeOption(
                        label = stringResource(R.string.settings_mode_system),
                        selected = themeState.mode == ThemeMode.SYSTEM,
                        onClick = { themeState.updateMode(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.surface
                } else {
                    Color.Transparent
                },
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun ThemeStyleOption(
    style: ThemeStyle,
    label: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewTokens = tokensFor(style, dark = false)
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 0.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        ),
        shadowElevation = if (selected) 4.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThemeStylePreview(style = style, previewTokens = previewTokens)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ThemeStylePreview(
    style: ThemeStyle,
    previewTokens: com.anfaro.courier.core.designsystem.theme.CourierTokens,
) {
    when (style) {
        ThemeStyle.MD3 -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6366F1).copy(alpha = 0.35f),
                            Color(0xFFEC4899).copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.5f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(width = 72.dp, height = 14.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(Color.White.copy(alpha = 0.7f)),
            )
        }
        ThemeStyle.CLAY -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Color(0xFFFFF7EF))
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                previewTokens.pastels.take(3).forEach { (bg, _) ->
                    Box(
                        modifier = Modifier
                            .size(width = 30.dp, height = 24.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(bg),
                    )
                }
            }
        }
        ThemeStyle.NEU -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Color(0xFFE0E5EC))
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xFFE0E5EC)),
                )
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xFF4A7DFF)),
                )
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xFFD3DCE8)),
                )
            }
        }
        ThemeStyle.CLI -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.small)
                .background(Color(0xFF0D1117))
                .padding(8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "$ courier --status",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3FB950),
                )
                Text(
                    text = "0 errors · 12 routes",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF8B949E),
                )
            }
        }
    }
}
