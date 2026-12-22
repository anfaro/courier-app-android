package com.anfaro.courier.feature.admin

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.PredictiveBackHandler
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.components.StatusPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AdminRoute(
    modifier: Modifier = Modifier,
    viewModel: AdminViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCsvText by remember { mutableStateOf<String?>(null) }
    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    val exportSavedText = stringResource(R.string.admin_export_saved)
    val exportFailedText = stringResource(R.string.admin_export_failed)
    val backupSavedText = stringResource(R.string.admin_backup_saved)
    val noDataText = stringResource(R.string.admin_import_no_data)

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        val text = pendingCsvText
        pendingCsvText = null
        if (uri != null && text != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            output.write(text.encodeToByteArray())
                        } ?: throw IllegalStateException("Could not open destination")
                    }.isSuccess
                }
                viewModel.showMessage(if (saved) exportSavedText else exportFailedText)
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gzip"),
    ) { uri: Uri? ->
        val bytes = pendingBackupBytes
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            output.write(bytes)
                        } ?: throw IllegalStateException("Could not open destination")
                    }.isSuccess
                }
                viewModel.showMessage(if (saved) backupSavedText else exportFailedText)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    }.getOrNull()
                }
                if (text != null) {
                    viewModel.prepareImport(text)
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.readBytes()
                    }.getOrNull()
                }
                if (bytes != null) {
                    viewModel.prepareRestore(bytes)
                }
            }
        }
    }

    val predictiveBack = remember { androidx.compose.animation.core.Animatable(0f) }
    var predictiveCompleted by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = state.selectedUserId != null) { progress ->
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            viewModel.closeUser()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(180))
            throw e
        }
    }
    LaunchedEffect(state.selectedUserId) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(220))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.selectedUserId != null) {
            Box(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val pr = predictiveBack.value
                    alpha = 1f - 0.15f * pr
                    scaleX = 1f - 0.06f * pr
                    scaleY = 1f - 0.06f * pr
                },
            ) {
            AdminUserPerformanceScreen(
                state = state,
                onBack = viewModel::closeUser,
            )
            }
        } else {
            AdminHubScreen(
                state = state,
                onRefresh = viewModel::refreshAll,
                onOpenUser = viewModel::openUser,
                onRunMaintenance = viewModel::runMaintenance,
                onLoadDatabase = viewModel::loadDatabase,
                onLogTypeChange = viewModel::setLogType,
                onLogQueryChange = viewModel::setLogQuery,
                onLogSearch = { viewModel.loadLogs(reset = true) },
                onLoadMoreLogs = { viewModel.loadLogs(reset = false) },
                onExportCustomers = {
                    viewModel.exportCustomersCsv { result ->
                        result.onSuccess { csv ->
                            if (csv.isBlank()) {
                                viewModel.showMessage(noDataText)
                            } else {
                                pendingCsvText = csv
                                csvExportLauncher.launch("customers-${LocalDate.now()}.csv")
                            }
                        }.onFailure { error ->
                            viewModel.showMessage(error.message ?: exportFailedText)
                        }
                    }
                },
                onExportClusters = {
                    viewModel.exportClustersCsv { result ->
                        result.onSuccess { csv ->
                            if (csv.isBlank()) {
                                viewModel.showMessage(noDataText)
                            } else {
                                pendingCsvText = csv
                                csvExportLauncher.launch("clusters-${LocalDate.now()}.csv")
                            }
                        }.onFailure { error ->
                            viewModel.showMessage(error.message ?: exportFailedText)
                        }
                    }
                },
                onExportTable = { table ->
                    if (table == "customers") {
                        viewModel.exportCustomersCsv { result ->
                            result.onSuccess { csv ->
                                if (csv.isBlank()) {
                                    viewModel.showMessage(noDataText)
                                } else {
                                    pendingCsvText = csv
                                    csvExportLauncher.launch("customers-${LocalDate.now()}.csv")
                                }
                            }.onFailure { error ->
                                viewModel.showMessage(error.message ?: exportFailedText)
                            }
                        }
                    } else {
                        viewModel.exportClustersCsv { result ->
                            result.onSuccess { csv ->
                                if (csv.isBlank()) {
                                    viewModel.showMessage(noDataText)
                                } else {
                                    pendingCsvText = csv
                                    csvExportLauncher.launch("clusters-${LocalDate.now()}.csv")
                                }
                            }.onFailure { error ->
                                viewModel.showMessage(error.message ?: exportFailedText)
                            }
                        }
                    }
                },
                onPickImportCsv = {
                    importLauncher.launch(arrayOf("text/csv", "text/plain", "*/*"))
                },
                onImportCustomers = viewModel::importCustomers,
                onDownloadBackup = {
                    viewModel.downloadBackup { result ->
                        result.onSuccess { bytes ->
                            pendingBackupBytes = bytes
                            backupLauncher.launch("backup-${LocalDate.now()}.json.gz")
                        }.onFailure { error ->
                            viewModel.showMessage(error.message ?: exportFailedText)
                        }
                    }
                },
                onPickRestoreFile = {
                    restoreLauncher.launch(arrayOf("application/json", "application/gzip", "*/*"))
                },
                onWipeData = viewModel::wipeData,
            )
        }

        val notifyAdmin = rememberCourierNotifier()
        LaunchedEffect(state.message) {
            val text = state.message
            if (!text.isNullOrBlank()) {
                notifyAdmin(text)
                viewModel.dismissMessage()
            }
        }
    }

    state.restorePreview?.let { preview ->
        var truncate by remember(preview) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = viewModel::dismissRestorePreview,
            title = { Text(stringResource(R.string.admin_restore_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(
                            R.string.admin_restore_tables_found,
                            preview.totalRows,
                            preview.tableCounts.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Switch(
                            checked = truncate,
                            onCheckedChange = { truncate = it },
                            enabled = !state.isRestoring,
                        )
                        Text(
                            text = stringResource(R.string.admin_restore_clear_before),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isRestoring,
                    onClick = { viewModel.confirmRestore(truncate) },
                ) {
                    if (state.isRestoring) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.admin_restore_execute_btn))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isRestoring,
                    onClick = viewModel::dismissRestorePreview,
                ) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }
}

@Composable
private fun AdminHubScreen(
    state: AdminUiState,
    onRefresh: () -> Unit,
    onOpenUser: (String) -> Unit,
    onRunMaintenance: (String, String?) -> Unit,
    onLoadDatabase: () -> Unit,
    onLogTypeChange: (String) -> Unit,
    onLogQueryChange: (String) -> Unit,
    onLogSearch: () -> Unit,
    onLoadMoreLogs: () -> Unit,
    onExportCustomers: () -> Unit,
    onExportClusters: () -> Unit,
    onExportTable: (String) -> Unit,
    onPickImportCsv: () -> Unit,
    onImportCustomers: () -> Unit,
    onDownloadBackup: () -> Unit,
    onPickRestoreFile: () -> Unit,
    onWipeData: () -> Unit,
) {
    if (!state.isSuperAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            CourierCard(modifier = Modifier.fillMaxWidth()) {
                EmptyState(
                    title = stringResource(R.string.admin_forbidden),
                    body = "",
                )
            }
        }
        return
    }

    var pendingMaintenance by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var wipeStep by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.admin_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_admin_refresh),
                    )
                }
            }
        }

        item {
            HealthCard(state = state)
        }

        item {
            FleetCard(
                state = state,
                onOpenUser = onOpenUser,
                onRefresh = onRefresh,
            )
        }

        item {
            LogsCard(
                state = state,
                onTypeChange = onLogTypeChange,
                onQueryChange = onLogQueryChange,
                onSearch = onLogSearch,
                onLoadMore = onLoadMoreLogs,
            )
        }

        item {
            MaintenanceCard(
                state = state,
                onRunMaintenance = { action, table -> pendingMaintenance = action to table },
                onExportTable = onExportTable,
                onRefresh = onLoadDatabase,
            )
        }

        item {
            DataManagementCard(
                state = state,
                onPickImportCsv = onPickImportCsv,
                onImportCustomers = onImportCustomers,
                onExportCustomers = onExportCustomers,
                onExportClusters = onExportClusters,
            )
        }

        item {
            BackupRestoreCard(
                state = state,
                onDownloadBackup = onDownloadBackup,
                onPickRestoreFile = onPickRestoreFile,
            )
        }

        item {
            DangerZoneCard(
                isWiping = state.isWiping,
                onWipeClick = { wipeStep = 1 },
            )
        }
    }

    pendingMaintenance?.let { (action, table) ->
        AlertDialog(
            onDismissRequest = { pendingMaintenance = null },
            title = { Text(stringResource(R.string.admin_maintenance_confirm_title)) },
            text = { Text(stringResource(R.string.admin_maintenance_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingMaintenance = null
                        onRunMaintenance(action, table)
                    },
                ) {
                    Text(stringResource(R.string.admin_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMaintenance = null }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }

    when (wipeStep) {
        1 -> AlertDialog(
            onDismissRequest = { wipeStep = 0 },
            title = { Text(stringResource(R.string.admin_wipe_confirm_title)) },
            text = { Text(stringResource(R.string.admin_wipe_confirm_1_msg)) },
            confirmButton = {
                TextButton(onClick = { wipeStep = 2 }) {
                    Text(stringResource(R.string.admin_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { wipeStep = 0 }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
        2 -> AlertDialog(
            onDismissRequest = { wipeStep = 0 },
            title = { Text(stringResource(R.string.admin_wipe_confirm_final_title)) },
            text = { Text(stringResource(R.string.admin_wipe_confirm_final_msg)) },
            confirmButton = {
                TextButton(onClick = { wipeStep = 3 }) {
                    Text(
                        text = stringResource(R.string.admin_wipe_execute_btn),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { wipeStep = 0 }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
        3 -> WipeCodeDialog(
            isWiping = state.isWiping,
            onDismiss = { wipeStep = 0 },
            onConfirm = {
                wipeStep = 0
                onWipeData()
            },
        )
    }
}

@Composable
private fun WipeCodeDialog(
    isWiping: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {
            if (!isWiping) onDismiss()
        },
        title = { Text(stringResource(R.string.admin_wipe_verification)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.admin_wipe_type_code, "CONFIRM-WIPE"),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    enabled = !isWiping,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = code == "CONFIRM-WIPE" && !isWiping,
                onClick = onConfirm,
            ) {
                if (isWiping) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = stringResource(R.string.admin_wipe_execute_btn),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isWiping, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
private fun HealthCard(state: AdminUiState) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader(title = stringResource(R.string.admin_health_title))
                val ping = state.pingMs
                if (ping != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = if (ping >= 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    shape = CircleShape,
                                ),
                        )
                        Text(
                            text = if (ping >= 0) {
                                "${ping}ms"
                            } else {
                                stringResource(R.string.admin_health_offline)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (state.healthStats.isEmpty()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                state.healthStats.chunked(2).forEach { rowStats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowStats.forEach { stat ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stat.value.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stat.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (rowStats.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetCard(
    state: AdminUiState,
    onOpenUser: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader(title = stringResource(R.string.admin_fleet_title))
                Text(
                    text = stringResource(R.string.admin_fleet_users, state.users.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when {
                state.usersLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
                state.usersError != null -> Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = state.usersError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(onClick = onRefresh) {
                        Text(stringResource(R.string.admin_refresh))
                    }
                }
                state.users.isEmpty() -> Text(
                    text = stringResource(R.string.admin_fleet_no_users),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    var fleetExpanded by remember { mutableStateOf(false) }
                    val visibleUsers = if (fleetExpanded) state.users else state.users.take(10)
                    visibleUsers.forEach { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUser(user.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.name.firstOrNull()?.uppercase() ?: "?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RolePill(role = user.role)
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.cd_admin_open_user),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    }
                    if (state.users.size > 10) {
                        TextButton(onClick = { fleetExpanded = !fleetExpanded }) {
                            Text(
                                text = stringResource(
                                    if (fleetExpanded) R.string.admin_fleet_show_less
                                    else R.string.admin_fleet_show_all,
                                    state.users.size,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RolePill(role: String) {
    val (container, content) = when (role) {
        "superadmin" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "hubmanager" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "dispatcher" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    StatusPill(
        text = role.uppercase(),
        containerColor = container,
        contentColor = content,
    )
}

@Composable
private fun LogsCard(
    state: AdminUiState,
    onTypeChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
) {
    var selectedLog by remember { mutableStateOf<com.anfaro.courier.core.network.model.AdminLogEntryDto?>(null) }
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_logs_title))

            state.logStats?.let { stats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LogStatMini(
                        label = stringResource(R.string.admin_logs_activity),
                        today = stats.activity.today,
                        total = stats.activity.total,
                        modifier = Modifier.weight(1f),
                    )
                    LogStatMini(
                        label = stringResource(R.string.admin_logs_errors),
                        today = stats.errors.today,
                        total = stats.errors.total,
                        modifier = Modifier.weight(1f),
                    )
                    LogStatMini(
                        label = stringResource(R.string.admin_logs_access),
                        today = stats.access.today,
                        total = stats.access.total,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.logType == "activity",
                    onClick = { onTypeChange("activity") },
                    label = { Text(stringResource(R.string.admin_logs_activity)) },
                )
                FilterChip(
                    selected = state.logType == "errors",
                    onClick = { onTypeChange("errors") },
                    label = { Text(stringResource(R.string.admin_logs_errors)) },
                )
                FilterChip(
                    selected = state.logType == "access",
                    onClick = { onTypeChange("access") },
                    label = { Text(stringResource(R.string.admin_logs_access)) },
                )
            }

            OutlinedTextField(
                value = state.logQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                placeholder = { Text(stringResource(R.string.admin_logs_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_admin_search),
                    )
                },
                trailingIcon = {
                    if (state.logQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_admin_clear_search),
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            )

            when {
                state.logsLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
                state.logEntries.isEmpty() -> Text(
                    text = stringResource(R.string.admin_logs_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    state.logEntries.forEach { entry ->
                        LogEntryRow(entry = entry, onClick = { selectedLog = entry })
                    }
                    if (state.logsHasMore) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.logsLoadingMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.logsLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.admin_logs_load_more))
                        }
                    }
                }
            }
        }
    }

    selectedLog?.let { entry ->
        LogDetailSheet(entry = entry, onDismiss = { selectedLog = null })
    }
}

@Composable
private fun LogStatMini(label: String, today: Int, total: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$today / $total",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.admin_logs_today) + " / " + stringResource(R.string.admin_logs_total),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogDetailSheet(
    entry: com.anfaro.courier.core.network.model.AdminLogEntryDto,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.admin_logs_details),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = formatLogTimestamp(entry.createdAt ?: entry.timestamp) +
                    listOfNotNull(entry.level, entry.category, entry.userName)
                        .joinToString(" · ", prefix = " — "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val message = entry.message ?: entry.action
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                val errorMessage = entry.errorMessage
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.admin_logs_error_message),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    SelectionContainer {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        )
                    }
                }
                val detailsText = entry.details
                if (!detailsText.isNullOrBlank() && detailsText != errorMessage) {
                    SelectionContainer {
                        Text(
                            text = detailsText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                val stackTraceText = entry.stackTrace
                if (!stackTraceText.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.admin_logs_stack_trace),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        Text(
                            text = stackTraceText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val metaLines = listOfNotNull(
                    entry.pathname?.let { "path: $it" },
                    entry.ipAddress?.let { "ip: $it" },
                    entry.userAgent?.let { "ua: $it" },
                    entry.targetId?.let { "target: $it" },
                    entry.userId?.let { "userId: $it" },
                )
                if (metaLines.isNotEmpty()) {
                    Text(
                        text = metaLines.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LogEntryRow(
    entry: com.anfaro.courier.core.network.model.AdminLogEntryDto,
    onClick: () -> Unit = {},
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatLogTimestamp(entry.createdAt ?: entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val level = entry.level
                if (!level.isNullOrBlank()) {
                    StatusPill(text = level.uppercase())
                }
            }
            val message = entry.message ?: entry.action ?: entry.details
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            val rowErrorMessage = entry.errorMessage
            if (!rowErrorMessage.isNullOrBlank()) {
                Text(
                    text = rowErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val meta = listOfNotNull(entry.category, entry.userName, entry.details?.takeIf { it != message })
                .joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MaintenanceCard(
    state: AdminUiState,
    onRunMaintenance: (String, String?) -> Unit,
    onExportTable: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader(title = stringResource(R.string.admin_maintenance_title))
                if (state.dbLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatSummaryCard(
                    value = state.dbTables.size.toString(),
                    label = stringResource(R.string.admin_maintenance_tables),
                    modifier = Modifier.weight(1f),
                )
                StatSummaryCard(
                    value = formatCount(state.dbTotalRows),
                    label = stringResource(R.string.admin_maintenance_total_rows),
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.dbTables.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.admin_maintenance_table_header).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.admin_maintenance_rows_header).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.dbTables.forEach { table ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = table.table_name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatCount(table.row_count),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val vacuumKey = "vacuum" + table.table_name
                        TextButton(
                            enabled = state.runningMaintenanceKey == null,
                            onClick = { onRunMaintenance("vacuum", table.table_name) },
                        ) {
                            if (state.runningMaintenanceKey == vacuumKey) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.admin_maintenance_vacuum))
                            }
                        }
                        if (table.table_name == "customers" || table.table_name == "clusters") {
                            TextButton(onClick = { onExportTable(table.table_name) }) {
                                Text(stringResource(R.string.admin_maintenance_csv))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onRunMaintenance("vacuum", null) },
                    enabled = state.runningMaintenanceKey == null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.admin_maintenance_vacuum_all), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onRunMaintenance("analyze", null) },
                    enabled = state.runningMaintenanceKey == null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.admin_maintenance_analyze_all), maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onRunMaintenance("reindex", null) },
                    enabled = state.runningMaintenanceKey == null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.admin_maintenance_reindex_all), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !state.dbLoading,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.admin_refresh))
                }
            }
            if (state.runningMaintenanceKey != null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun StatSummaryCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DataManagementCard(
    state: AdminUiState,
    onPickImportCsv: () -> Unit,
    onImportCustomers: () -> Unit,
    onExportCustomers: () -> Unit,
    onExportClusters: () -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_import_title))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPickImportCsv),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Upload,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = stringResource(R.string.admin_import_select_csv),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.admin_import_headers_info),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.heightIn(max = 36.dp),
                    )
                }
            }

            if (state.importRowCount > 0) {
                Text(
                    text = stringResource(R.string.admin_import_rows_preview, state.importPreviewRows.size, state.importRowCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.importPreviewRows.forEach { row ->
                        Text(
                            text = row.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Button(
                onClick = onImportCustomers,
                enabled = state.importRowCount > 0 && !state.isImporting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    stringResource(
                        if (state.isImporting) R.string.admin_import_importing else R.string.admin_import_import_btn,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportCustomers,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.admin_import_export_btn), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportClusters,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.admin_import_export_clusters_btn), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun BackupRestoreCard(
    state: AdminUiState,
    onDownloadBackup: () -> Unit,
    onPickRestoreFile: () -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_backup_title))
            Text(
                text = stringResource(R.string.admin_backup_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onDownloadBackup,
                enabled = !state.isBackupDownloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isBackupDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.admin_backup_downloading))
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.admin_backup_download_btn))
                }
            }
            OutlinedButton(
                onClick = onPickRestoreFile,
                enabled = !state.isRestoring,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Upload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.admin_restore_btn))
            }
            Text(
                text = stringResource(R.string.admin_restore_pick_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DangerZoneCard(
    isWiping: Boolean,
    onWipeClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_danger_zone),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.admin_wipe_desc),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(
                onClick = onWipeClick,
                enabled = !isWiping,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                if (isWiping) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.admin_wipe_executing))
                } else {
                    Text(stringResource(R.string.admin_wipe_btn))
                }
            }
        }
    }
}

@Composable
private fun AdminUserPerformanceScreen(
    state: AdminUiState,
    onBack: () -> Unit,
) {
    val performance = state.performance
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_admin_back),
                )
            }
            Text(
                text = performance?.user?.name ?: "",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        when {
            state.performanceLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.performanceError != null || performance == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                CourierCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyState(
                        title = state.performanceError ?: stringResource(R.string.admin_perf_user_not_found),
                        body = "",
                    )
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(56.dp),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = performance.user.name.firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = performance.user.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = performance.user.email,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                RolePill(role = performance.user.role)
                            }
                        }
                    }
                }

                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SectionHeader(title = stringResource(R.string.admin_perf_delivery_stats))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PerfStatCard(
                                    value = performance.delivery.totalSessions.toString(),
                                    label = stringResource(R.string.admin_perf_sessions),
                                    modifier = Modifier.weight(1f),
                                )
                                PerfStatCard(
                                    value = performance.delivery.totalAssigned.toString(),
                                    label = stringResource(R.string.admin_perf_assigned),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PerfStatCard(
                                    value = performance.delivery.totalDelivered.toString(),
                                    label = stringResource(R.string.admin_perf_delivered),
                                    modifier = Modifier.weight(1f),
                                )
                                PerfStatCard(
                                    value = "${formatDeliveryRate(performance.delivery.deliveryRate)}%",
                                    label = stringResource(R.string.admin_perf_rate),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SectionHeader(title = stringResource(R.string.admin_perf_earnings))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = formatRupiah(performance.earnings.totalEarnings),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = stringResource(R.string.admin_perf_total_delivered),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${formatRupiah(performance.earnings.ratePerPackage.toLong())} ${stringResource(R.string.admin_perf_per_package)} · ${stringResource(R.string.admin_perf_period)} ${formatSessionDate(performance.earnings.cutoffStart)} – ${formatSessionDate(performance.earnings.cutoffEnd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (performance.earnings.dailyBreakdown.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.admin_perf_no_sessions_period),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                performance.earnings.dailyBreakdown.forEach { day ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = formatSessionDate(day.date),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${day.delivered} ${stringResource(R.string.admin_perf_packages)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = formatRupiah(day.earnings),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SectionHeader(title = stringResource(R.string.admin_perf_recent_sessions))
                            if (performance.recentSessions.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.admin_perf_no_sessions),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                performance.recentSessions.forEach { session ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = formatSessionDate(session.date),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${session.deliveredPackages}/${session.totalPackages} ${stringResource(R.string.admin_perf_delivered_label)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        StatusPill(
                                            text = stringResource(
                                                if (session.finalized) {
                                                    R.string.admin_perf_finalized
                                                } else {
                                                    R.string.admin_perf_open
                                                },
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    CourierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SectionHeader(title = stringResource(R.string.admin_perf_visit_activity))
                                Text(
                                    text = performance.visits.totalVisits.toString(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (performance.visits.recentVisits.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.admin_perf_no_visits),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                performance.visits.recentVisits.forEach { visit ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = visit.customerName ?: stringResource(R.string.admin_perf_unknown),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = formatVisitTimestamp(visit.visitedAt),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (!visit.checkedOutAt.isNullOrBlank()) {
                                            Text(
                                                text = "→ ${formatVisitTimestamp(visit.checkedOutAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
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
private fun PerfStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun formatCount(value: Long): String = String.format(Locale("in", "ID"), "%,d", value)

private fun formatRupiah(amount: Long): String = "Rp " + formatCount(amount)

private fun formatDeliveryRate(rate: Double): String {
    val formatted = String.format(Locale.US, "%.1f", rate)
    return formatted.removeSuffix(".0")
}

private val SESSION_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

private fun formatSessionDate(date: String?): String {
    if (date.isNullOrBlank()) return "-"
    return runCatching { LocalDate.parse(date.take(10)).format(SESSION_DATE_FORMATTER) }
        .getOrDefault(date)
}

private val VISIT_TIMESTAMP_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatVisitTimestamp(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return "-"
    return runCatching {
        Instant.parse(timestamp)
            .atZone(ZoneId.of("Asia/Jakarta"))
            .format(VISIT_TIMESTAMP_FORMATTER)
    }.getOrElse {
        timestamp.take(16).replace('T', ' ')
    }
}

private fun formatLogTimestamp(timestamp: String?): String = formatVisitTimestamp(timestamp)
