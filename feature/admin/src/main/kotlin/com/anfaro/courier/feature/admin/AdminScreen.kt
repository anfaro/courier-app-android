package com.anfaro.courier.feature.admin

import android.net.Uri
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Error
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonNull
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.dao.ClusterWithCount
import com.anfaro.courier.core.network.model.AdminUserDto
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierCard
import com.anfaro.courier.core.designsystem.components.SkeletonBox
import com.anfaro.courier.core.designsystem.components.CourierStatTile
import com.anfaro.courier.core.designsystem.components.CourierSearchField
import com.anfaro.courier.core.designsystem.components.CourierDetailAppBar
import androidx.compose.material3.HorizontalDivider
import com.anfaro.courier.core.designsystem.components.CourierModalBottomSheet
import com.anfaro.courier.core.designsystem.components.rememberCourierNotifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.PredictiveBackHandler
import com.anfaro.courier.core.designsystem.components.EmptyState
import com.anfaro.courier.core.designsystem.components.SectionHeader
import com.anfaro.courier.core.designsystem.components.StatusPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AdminRoute(
    tab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
    onSubScreenOpen: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AdminViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Performance / table-browser sub-screens take over the shell
    // app bar (full-screen detail treatment).
    LaunchedEffect(state.selectedUserId, state.browserTable) {
        onSubScreenOpen(state.selectedUserId != null || state.browserTable != null)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSubScreenOpen(false) }
    }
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
    PredictiveBackHandler(enabled = state.selectedUserId != null || state.browserTable != null) { progress ->
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            viewModel.closeTopAdminScreen()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(180))
            throw e
        }
    }
    LaunchedEffect(state.selectedUserId, state.browserTable) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(0f, androidx.compose.animation.core.tween(220))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.browserTable != null && state.selectedUserId == null) {
            Box(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val pr = predictiveBack.value
                    alpha = 1f - 0.15f * pr
                    scaleX = 1f - 0.06f * pr
                    scaleY = 1f - 0.06f * pr
                },
            ) {
                TableBrowserScreen(
                    state = state,
                    onBack = viewModel::closeTableBrowser,
                    onQueryChange = viewModel::setBrowserQuery,
                    onSearch = { viewModel.loadBrowser(reset = true) },
                    onLoadMore = { viewModel.loadBrowser(reset = false) },
                )
            }
        } else if (state.selectedUserId != null) {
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
                tab = tab,
                onSelectTab = onSelectTab,
                onRefresh = viewModel::refreshAll,
                onCreateUser = viewModel::createUser,
                onUpdateUserRole = viewModel::updateUserRole,
                onResetUserPassword = viewModel::resetUserPassword,
                onDeleteUser = viewModel::deleteManagedUser,
                onOpenUser = viewModel::openUser,
                onOpenTableBrowser = viewModel::openTableBrowser,
                onPruneLogs = viewModel::pruneLogs,
                onLoadSyncMore = { viewModel.loadSyncInspector(reset = false) },
                onOpenSyncUser = { userId ->
                    onSelectTab(AdminTab.Users)
                    viewModel.openUser(userId)
                },
                onRunGeocode = { viewModel.runGeocodeBatch(25) },
                onBulkDeleteCustomers = viewModel::bulkDeleteCustomers,
                onBulkDeleteClusters = viewModel::bulkDeleteClusters,
                onBulkAssignCluster = viewModel::bulkAssignCluster,
                bulkCustomers = viewModel.bulkCustomers,
                bulkClusters = viewModel.bulkClusters,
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
                    viewModel.exportTableCsv(table) { result ->
                        result.onSuccess { csv ->
                            if (csv.isBlank()) {
                                viewModel.showMessage(noDataText)
                            } else {
                                pendingCsvText = csv
                                csvExportLauncher.launch("$table-${LocalDate.now()}.csv")
                            }
                        }.onFailure { error ->
                            viewModel.showMessage(error.message ?: exportFailedText)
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
    tab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
    onRefresh: () -> Unit,
    onCreateUser: (String, String, String, String) -> Unit,
    onUpdateUserRole: (String, String) -> Unit,
    onResetUserPassword: (String, String) -> Unit,
    onDeleteUser: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTableBrowser: (String) -> Unit,
    onPruneLogs: (String, Int) -> Unit,
    onLoadSyncMore: () -> Unit,
    onOpenSyncUser: (String) -> Unit,
    onRunGeocode: () -> Unit,
    onBulkDeleteCustomers: (List<String>) -> Unit,
    onBulkDeleteClusters: (List<String>) -> Unit,
    onBulkAssignCluster: (List<String>, String, Boolean) -> Unit,
    bulkCustomers: kotlinx.coroutines.flow.StateFlow<List<com.anfaro.courier.core.database.entity.CustomerEntity>>,
    bulkClusters: kotlinx.coroutines.flow.StateFlow<List<com.anfaro.courier.core.database.dao.ClusterWithCount>>,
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
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_admin_refresh),
                    )
                }
            }
        }

        when (tab) {
            AdminTab.Overview -> {
                item { HealthCard(state = state) }
                item {
                    OverviewStatsCard(
                        state = state,
                        onSelectTab = onSelectTab,
                    )
                }
                item {
                    SyncInspectorCard(
                        state = state,
                        onLoadMore = onLoadSyncMore,
                        onOpenUser = onOpenSyncUser,
                    )
                }
            }
            AdminTab.Users -> item {
                FleetCard(
                    state = state,
                    onOpenUser = onOpenUser,
                    onRefresh = onRefresh,
                    onCreateUser = onCreateUser,
                    onUpdateUserRole = onUpdateUserRole,
                    onResetUserPassword = onResetUserPassword,
                    onDeleteUser = onDeleteUser,
                )
            }
            AdminTab.Database -> item {
                MaintenanceCard(
                    state = state,
                    onRunMaintenance = { action, table -> pendingMaintenance = action to table },
                    onExportTable = onExportTable,
                    onBrowseTable = onOpenTableBrowser,
                    onRefresh = onLoadDatabase,
                )
            }
            AdminTab.Logs -> item {
                LogsCard(
                    state = state,
                    onTypeChange = onLogTypeChange,
                    onQueryChange = onLogQueryChange,
                    onSearch = onLogSearch,
                    onLoadMore = onLoadMoreLogs,
                    onPruneLogs = onPruneLogs,
                )
            }
            AdminTab.Data -> {
                item {
                    BulkToolsCard(
                        state = state,
                        customers = bulkCustomers,
                        clusters = bulkClusters,
                        onRunGeocode = onRunGeocode,
                        onBulkDeleteCustomers = onBulkDeleteCustomers,
                        onBulkDeleteClusters = onBulkDeleteClusters,
                        onBulkAssignCluster = onBulkAssignCluster,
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
                    val tone = when {
                        ping < 0 -> MaterialTheme.colorScheme.error
                        ping < 500 -> MaterialTheme.colorScheme.tertiary
                        ping < 2000 -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color = tone, shape = CircleShape),
                        )
                        Text(
                            text = if (ping >= 0) {
                                "${formatCount(ping)}ms"
                            } else {
                                stringResource(R.string.admin_health_offline)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tone,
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
                            val scheme = MaterialTheme.colorScheme
                            val (tileIcon, tileBg, tileFg) = when {
                                stat.label.contains("customer", ignoreCase = true) ->
                                    Triple(Icons.Outlined.People, scheme.primaryContainer, scheme.onPrimaryContainer)
                                stat.label.contains("cluster", ignoreCase = true) ->
                                    Triple(Icons.Outlined.Hub, scheme.secondaryContainer, scheme.onSecondaryContainer)
                                stat.label.contains("user", ignoreCase = true) ->
                                    Triple(Icons.Outlined.Person, scheme.tertiaryContainer, scheme.onTertiaryContainer)
                                else ->
                                    Triple(Icons.Outlined.Article, scheme.surfaceContainerHighest, scheme.onSurface)
                            }
                            CourierStatTile(
                                value = formatCount(stat.value.toLong()),
                                label = stat.label,
                                icon = tileIcon,
                                containerColor = tileBg,
                                contentColor = tileFg,
                                modifier = Modifier.weight(1f),
                            )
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
    onCreateUser: (String, String, String, String) -> Unit,
    onUpdateUserRole: (String, String) -> Unit,
    onResetUserPassword: (String, String) -> Unit,
    onDeleteUser: (String) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var roleTarget by remember { mutableStateOf<com.anfaro.courier.core.network.model.AdminUserDto?>(null) }
    var resetTarget by remember { mutableStateOf<com.anfaro.courier.core.network.model.AdminUserDto?>(null) }
    var deleteTarget by remember { mutableStateOf<com.anfaro.courier.core.network.model.AdminUserDto?>(null) }
    var menuUserId by remember { mutableStateOf<String?>(null) }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.admin_fleet_users, state.users.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showCreate = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.admin_user_create))
                    }
                }
            }
            if (state.users.isNotEmpty()) {
                val perUser = state.syncInspector?.perUser.orEmpty()
                val activeCount = perUser.count { entry ->
                    entry.lastAt?.let { last ->
                        runCatching {
                            Duration.between(Instant.parse(last), Instant.now()).toHours() < 24
                        }.getOrDefault(false)
                    } ?: false
                }
                val totalChanges = perUser.sumOf { it.changes }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CourierStatTile(
                        value = formatCount(state.users.size.toLong()),
                        label = stringResource(R.string.admin_tab_users),
                        icon = Icons.Outlined.People,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    CourierStatTile(
                        value = formatCount(activeCount.toLong()),
                        label = stringResource(R.string.admin_fleet_active_24h),
                        icon = Icons.Outlined.Timeline,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CourierStatTile(
                        value = formatCount(totalChanges),
                        label = stringResource(R.string.admin_sync_total_changes),
                        icon = Icons.Outlined.Sync,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    CourierStatTile(
                        value = formatCount(
                            state.users.count { it.role == "superadmin" }.toLong(),
                        ),
                        label = stringResource(R.string.admin_fleet_superadmins),
                        icon = Icons.Outlined.AdminPanelSettings,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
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
                    visibleUsers.forEachIndexed { userIndex, user ->
                    if (userIndex > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 60.dp),
                        )
                    }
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
                            val activity = state.syncInspector?.perUser
                                ?.firstOrNull { it.userId == user.id }
                            val lastSyncText = activity?.lastAt?.let { formatAdminRelative(it) }
                            val changesText = activity?.changes?.let {
                                "${formatCount(it)} ${stringResource(R.string.admin_fleet_changes)}"
                            }
                            Text(
                                text = listOfNotNull(user.email, lastSyncText, changesText).joinToString(" \u00b7 "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RolePill(role = user.role)
                        Box {
                            IconButton(
                                onClick = { menuUserId = user.id },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.admin_user_actions),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            val soleSuperadmin = isSoleSuperAdmin(state.users, user.id)
                            DropdownMenu(
                                expanded = menuUserId == user.id,
                                onDismissRequest = { menuUserId = null },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.admin_user_change_role)) },
                                    enabled = !soleSuperadmin,
                                    onClick = {
                                        menuUserId = null
                                        roleTarget = user
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.admin_user_reset_password)) },
                                    onClick = {
                                        menuUserId = null
                                        resetTarget = user
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.admin_user_delete)) },
                                    enabled = !soleSuperadmin,
                                    onClick = {
                                        menuUserId = null
                                        deleteTarget = user
                                    },
                                )
                            }
                        }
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

    if (showCreate) {
        CreateUserDialog(
            busy = state.userActionLoading,
            onDismiss = { showCreate = false },
            onConfirm = { name, email, password, role ->
                showCreate = false
                onCreateUser(name, email, password, role)
            },
        )
    }
    roleTarget?.let { target ->
        RoleChangeDialog(
            user = target,
            busy = state.userActionLoading,
            onDismiss = { roleTarget = null },
            onConfirm = { role ->
                roleTarget = null
                onUpdateUserRole(target.id, role)
            },
        )
    }
    resetTarget?.let { target ->
        ResetPasswordDialog(
            user = target,
            busy = state.userActionLoading,
            onDismiss = { resetTarget = null },
            onConfirm = { password ->
                resetTarget = null
                onResetUserPassword(target.id, password)
            },
        )
    }
    deleteTarget?.let { target ->
        DeleteUserDialog(
            user = target,
            busy = state.userActionLoading,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                onDeleteUser(target.id)
            },
        )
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
    onPruneLogs: (String, Int) -> Unit,
) {
    var selectedLog by remember { mutableStateOf<com.anfaro.courier.core.network.model.AdminLogEntryDto?>(null) }
    var showPrune by remember { mutableStateOf(false) }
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
                    LogFilterTile(
                        label = stringResource(R.string.admin_logs_activity),
                        today = stats.activity.today,
                        total = stats.activity.total,
                        icon = Icons.Outlined.Timeline,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        selected = state.logType == "activity",
                        onClick = { onTypeChange("activity") },
                        modifier = Modifier.weight(1f),
                    )
                    LogFilterTile(
                        label = stringResource(R.string.admin_logs_errors),
                        today = stats.errors.today,
                        total = stats.errors.total,
                        icon = Icons.Outlined.Error,
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer,
                        selected = state.logType == "errors",
                        onClick = { onTypeChange("errors") },
                        modifier = Modifier.weight(1f),
                    )
                    LogFilterTile(
                        label = stringResource(R.string.admin_logs_access),
                        today = stats.access.today,
                        total = stats.access.total,
                        icon = Icons.Outlined.Lock,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                        selected = state.logType == "access",
                        onClick = { onTypeChange("access") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = { showPrune = true },
                    enabled = !state.isPruningLogs,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    if (state.isPruningLogs) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.admin_logs_prune))
                }
            }

            CourierSearchField(
                value = state.logQuery,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.admin_logs_search_hint),
                onSearch = onSearch,
                clearContentDescription = stringResource(R.string.cd_admin_clear_search),
                modifier = Modifier.fillMaxWidth(),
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

    if (showPrune) {
        PruneLogsDialog(
            currentType = state.logType,
            busy = state.isPruningLogs,
            onDismiss = { showPrune = false },
            onConfirm = { days ->
                showPrune = false
                onPruneLogs(state.logType, days)
            },
        )
    }

    LogDetailSheet(entry = selectedLog, onDismiss = { selectedLog = null })
}

@Composable
private fun LogFilterTile(
    label: String,
    today: Int,
    total: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    content: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onClick),
    ) {
        CourierStatTile(
            value = if (today > 0) {
                "${formatCount(today.toLong())} / ${formatCount(total.toLong())}"
            } else {
                formatCount(total.toLong())
            },
            label = label,
            icon = icon,
            containerColor = if (selected) container else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (selected) content else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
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
    entry: com.anfaro.courier.core.network.model.AdminLogEntryDto?,
    onDismiss: () -> Unit,
) {
    var shownEntry by remember { mutableStateOf(entry) }
    SideEffect { if (entry != null) shownEntry = entry }
    val effectiveEntry = entry ?: shownEntry

    CourierModalBottomSheet(
        show = entry != null,
        onDismissRequest = onDismiss,
    ) {
        val entry = effectiveEntry ?: return@CourierModalBottomSheet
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
    val accentColor = run {
        val normalized = entry.level?.lowercase().orEmpty()
        when {
            "error" in normalized || "fatal" in normalized -> MaterialTheme.colorScheme.error
            "warn" in normalized -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.secondary
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(modifier = Modifier.padding(end = 10.dp)) {
          Box(
              modifier = Modifier
                  .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                  .width(3.dp)
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(999.dp))
                  .background(accentColor),
          )
          Spacer(Modifier.width(10.dp))
          Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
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
                    val normalized = level.lowercase()
                    val (pillBg, pillFg) = when {
                        "error" in normalized || "fatal" in normalized ->
                            MaterialTheme.colorScheme.errorContainer to
                                MaterialTheme.colorScheme.onErrorContainer
                        "warn" in normalized ->
                            MaterialTheme.colorScheme.tertiaryContainer to
                                MaterialTheme.colorScheme.onTertiaryContainer
                        else ->
                            MaterialTheme.colorScheme.secondaryContainer to
                                MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    StatusPill(
                        text = level.uppercase(),
                        containerColor = pillBg,
                        contentColor = pillFg,
                    )
                }
            }
            val message = entry.message ?: entry.action ?: entry.details
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
            val meta = listOfNotNull(
                entry.category,
                entry.userName,
                entry.details?.takeIf { details ->
                    message == null || !message.contains(details)
                },
            ).joinToString(" · ")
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
}

@Composable
private fun MaintenanceCard(
    state: AdminUiState,
    onRunMaintenance: (String, String?) -> Unit,
    onExportTable: (String) -> Unit,
    onBrowseTable: (String) -> Unit,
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

            Text(
                text = "${formatCount(state.dbTables.size.toLong())} " +
                    "${stringResource(R.string.admin_maintenance_tables).lowercase()} \u00b7 " +
                    "${formatCount(state.dbTotalRows)} " +
                    "${stringResource(R.string.admin_maintenance_total_rows).lowercase()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.dbTables.isNotEmpty()) {
                var showEmptyTables by remember { mutableStateOf(false) }
                val activeTables = state.dbTables.filter { it.row_count > 0 }
                val emptyTables = state.dbTables.filter { it.row_count == 0L }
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
                activeTables.forEach { table ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBrowseTable(table.table_name) }
                            .padding(vertical = 4.dp),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val vacuumKey = "vacuum" + table.table_name
                        TextButton(
                            enabled = state.runningMaintenanceKey == null,
                            onClick = { onRunMaintenance("vacuum", table.table_name) },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            if (state.runningMaintenanceKey == vacuumKey) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.admin_maintenance_vacuum))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.clickable { onExportTable(table.table_name) },
                        ) {
                            Text(
                                text = stringResource(R.string.admin_maintenance_csv),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (emptyTables.isNotEmpty()) {
                    TextButton(onClick = { showEmptyTables = !showEmptyTables }) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.admin_maintenance_empty,
                                emptyTables.size,
                                emptyTables.size,
                            ),
                        )
                    }
                    if (showEmptyTables) {
                        emptyTables.forEach { table ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onBrowseTable(table.table_name) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = table.table_name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "0",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.admin_danger_zone))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onRunMaintenance("vacuum", null) },
                    enabled = state.runningMaintenanceKey == null,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    ),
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
                OutlinedButton(
                    onClick = { onRunMaintenance("reindex", null) },
                    enabled = state.runningMaintenanceKey == null,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.admin_maintenance_reindex_all), maxLines = 1)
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

/** Layout-matched loading skeleton for the performance screen:
 *  stat tiles, earnings rows, then session/visit rows. */
@Composable
private fun PerformanceSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.width(130.dp).height(14.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(2) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(2) {
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth().height(96.dp),
                            shape = RoundedCornerShape(24.dp),
                        )
                    }
                }
            }
        }
        SkeletonBox(
            modifier = Modifier.width(90.dp).height(14.dp),
        )
        SkeletonBox(
            modifier = Modifier.width(190.dp).height(34.dp),
        )
        SkeletonBox(
            modifier = Modifier.width(230.dp).height(12.dp),
        )
        repeat(5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.width(110.dp).height(14.dp))
                    SkeletonBox(modifier = Modifier.width(70.dp).height(12.dp))
                }
                SkeletonBox(modifier = Modifier.width(76.dp).height(14.dp))
            }
        }
        SkeletonBox(
            modifier = Modifier.width(140.dp).height(14.dp),
        )
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.width(110.dp).height(14.dp))
                    SkeletonBox(modifier = Modifier.width(90.dp).height(12.dp))
                }
                SkeletonBox(
                    modifier = Modifier.width(72.dp).height(24.dp),
                    shape = CircleShape,
                )
            }
        }
        SkeletonBox(
            modifier = Modifier.width(120.dp).height(14.dp),
        )
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.width(130.dp).height(14.dp))
                    SkeletonBox(modifier = Modifier.width(90.dp).height(12.dp))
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
    Column(modifier = Modifier.fillMaxSize()) {
        CourierDetailAppBar(
            title = performance?.user?.name ?: "",
            subtitle = performance?.user?.email,
            onBack = onBack,
            backContentDescription = stringResource(R.string.cd_admin_back),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {

        when {
            state.performanceLoading -> PerformanceSkeleton()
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
                                SectionHeader(title = stringResource(R.string.admin_perf_delivery_stats))
                                RolePill(role = performance.user.role)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PerfStatCard(
                                    value = formatCount(performance.delivery.totalSessions.toLong()),
                                    label = stringResource(R.string.admin_perf_sessions),
                                    icon = Icons.Outlined.CalendarMonth,
                                    container = MaterialTheme.colorScheme.primaryContainer,
                                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                PerfStatCard(
                                    value = formatCount(performance.delivery.totalAssigned.toLong()),
                                    label = stringResource(R.string.admin_perf_assigned),
                                    icon = Icons.Outlined.Inbox,
                                    container = MaterialTheme.colorScheme.secondaryContainer,
                                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PerfStatCard(
                                    value = formatCount(performance.delivery.totalDelivered.toLong()),
                                    label = stringResource(R.string.admin_perf_delivered),
                                    icon = Icons.Outlined.CheckCircle,
                                    container = MaterialTheme.colorScheme.tertiaryContainer,
                                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                PerfStatCard(
                                    value = "${formatDeliveryRate(performance.delivery.deliveryRate)}%",
                                    label = stringResource(R.string.admin_perf_rate),
                                    icon = Icons.Outlined.Speed,
                                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    content = MaterialTheme.colorScheme.onSurface,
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
                                text = "${formatRupiah(performance.earnings.ratePerPackage.toLong())} ${stringResource(R.string.admin_perf_per_package)} · ${stringResource(R.string.admin_perf_all_time)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${stringResource(R.string.admin_perf_period)} ${formatSessionDate(performance.earnings.cutoffStart)} – ${formatSessionDate(performance.earnings.cutoffEnd)}",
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
}

@Composable
private fun PerfStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    CourierStatTile(
        value = value,
        label = label,
        icon = icon,
        containerColor = container,
        contentColor = content,
        modifier = modifier,
    )
}

private fun formatCount(value: Long): String =
    java.text.NumberFormat.getNumberInstance(Locale.getDefault()).format(value)

/** Relative label for sync timestamps ("2h ago"); falls back to a
 *  short absolute format for unparseable/future values. */
@Composable
private fun formatAdminRelative(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return iso.take(16).replace('T', ' ')
    val age = java.time.Duration.between(instant, Instant.now())
    val minutes = age.toMinutes()
    return when {
        minutes < 1 -> stringResource(R.string.admin_time_just_now)
        minutes < 60 -> pluralStringResource(R.plurals.admin_time_minutes, minutes.toInt(), minutes.toInt())
        age.toHours() < 24 -> pluralStringResource(R.plurals.admin_time_hours, age.toHours().toInt(), age.toHours().toInt())
        age.toDays() < 365 -> pluralStringResource(R.plurals.admin_time_days, age.toDays().toInt(), age.toDays().toInt())
        else -> formatVisitTimestamp(iso)
    }
}

/** "phoneNumber" -> "Phone number", "housePictureUrl" -> "House picture URL". */
private fun humanizeColumnLabel(column: String): String {
    val words = mutableListOf<String>()
    val current = StringBuilder()
    column.replace('_', ' ').forEach { ch ->
        when {
            ch == ' ' -> {
                if (current.isNotEmpty()) {
                    words += current.toString()
                    current.clear()
                }
            }
            ch.isUpperCase() && current.isNotEmpty() &&
                (current.last().isLowerCase() || current.last().isDigit()) -> {
                words += current.toString()
                current.clear()
                current.append(ch)
            }
            else -> current.append(ch)
        }
    }
    if (current.isNotEmpty()) words += current.toString()
    val acronyms = setOf("url", "id", "ip", "uuid", "csv")
    return words.mapIndexed { index, word ->
        when {
            word.lowercase() in acronyms -> word.uppercase()
            index == 0 -> word.replaceFirstChar { it.uppercase() }
            else -> word.lowercase()
        }
    }.joinToString(" ")
}

private fun formatRupiah(amount: Long): String = "Rp " + formatCount(amount)

private fun formatDeliveryRate(rate: Double): String {
    val formatted = String.format(Locale.US, "%.1f", rate)
    return formatted.removeSuffix(".0")
}

private fun formatSessionDate(date: String?): String {
    if (date.isNullOrBlank()) return "-"
    val formatter = DateTimeFormatter.ofPattern(
        "d MMM yyyy",
        Locale.getDefault(),
    )
    return runCatching { LocalDate.parse(date.take(10)).format(formatter) }
        .getOrDefault(date)
}

private fun formatVisitTimestamp(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return "-"
    val formatter = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.getDefault())
    return runCatching {
        Instant.parse(timestamp)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }.getOrElse {
        timestamp.take(16).replace('T', ' ')
    }
}

private fun formatLogTimestamp(timestamp: String?): String = formatVisitTimestamp(timestamp)

// ---------------------------------------------------------------------------
// Admin mode: overview, sync inspector, table browser, bulk tools, dialogs
// ---------------------------------------------------------------------------

@Composable
private fun OverviewStatsCard(
    state: AdminUiState,
    onSelectTab: (AdminTab) -> Unit,
) {
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_overview_title))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CourierStatTile(
                    value = formatCount(state.syncInspector?.last24h ?: 0),
                    label = stringResource(R.string.admin_sync_last24h),
                    icon = Icons.Outlined.Timeline,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
                CourierStatTile(
                    value = formatCount(state.dbTotalRows),
                    label = stringResource(R.string.admin_maintenance_total_rows),
                    icon = Icons.Outlined.Storage,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CourierStatTile(
                    value = formatCount(state.syncInspector?.totalChanges ?: 0),
                    label = stringResource(R.string.admin_sync_total_changes),
                    icon = Icons.Outlined.Sync,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                CourierStatTile(
                    value = formatCount((state.logStats?.let { it.activity.total + it.errors.total + it.access.total } ?: 0).toLong()),
                    label = stringResource(R.string.admin_logs_total_label),
                    icon = Icons.Outlined.Article,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SyncInspectorCard(
    state: AdminUiState,
    onLoadMore: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val inspector = state.syncInspector
    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_sync_title))
            if (inspector == null) {
                if (state.syncLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        text = stringResource(R.string.admin_sync_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(
                        R.string.admin_sync_summary,
                        formatCount(inspector.last24h),
                        formatCount(inspector.totalChanges),
                        inspector.maxSeq?.toString() ?: "—",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (inspector.byEntity.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.admin_sync_by_entity),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val entityMax = inspector.byEntity.maxOfOrNull { it.count } ?: 1L
                    inspector.byEntity.take(6).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = entry.entity,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(118.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = (entry.count.toFloat() / entityMax).coerceIn(0f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                            Text(
                                text = formatCount(entry.count),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (inspector.perUser.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.admin_sync_per_user),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    inspector.perUser.take(8).forEach { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUser(user.userId) }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = (user.userName ?: user.userId).firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.userName ?: user.userId,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatAdminRelative(user.lastAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatCount(user.changes),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (state.syncRecentRows.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.admin_sync_recent),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    state.syncRecentRows.take(15).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            row.entity.startsWith("customer") ->
                                                MaterialTheme.colorScheme.primary
                                            row.entity.startsWith("session") ->
                                                MaterialTheme.colorScheme.tertiary
                                            "visit" in row.entity ->
                                                MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    ),
                            )
                            Text(
                                text = "#${row.seq}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${row.entity} · ${row.op}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = listOfNotNull(row.entityId, row.userName ?: row.userId).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatAdminRelative(row.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (state.syncHasMore) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.syncLoadingMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.syncLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.admin_logs_load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** List-row value: ISO timestamps become short locale dates (the row
 *  detail sheet keeps the raw value). Returns text to "isTimestamp". */
private fun formatBrowserListValue(
    value: kotlinx.serialization.json.JsonElement?,
): Pair<String, Boolean> {
    val raw = jsonValueText(value)
    val parsed = runCatching { Instant.parse(raw) }.getOrNull()
        ?: return raw to false
    val formatter = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.getDefault())
    return formatter.format(parsed.atZone(ZoneId.systemDefault())) to true
}

private fun jsonValueText(value: kotlinx.serialization.json.JsonElement?): String = when (value) {
    null, JsonNull -> "—"
    is JsonPrimitive -> value.content
    else -> value.toString().take(300)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TableBrowserScreen(
    state: AdminUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val table = state.browserTable.orEmpty()
    var selectedRow by remember(table) { mutableStateOf<JsonObject?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        CourierDetailAppBar(
            title = table,
            onBack = onBack,
            backContentDescription = stringResource(R.string.admin_browser_back),
        ) {
            StatusPill(text = formatCount(state.browserTotal))
        }
        CourierSearchField(
            value = state.browserQuery,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.admin_browser_search_hint),
            onSearch = onSearch,
            clearContentDescription = stringResource(R.string.cd_admin_clear_search),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when {
            state.browserLoading -> Box(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            state.browserRows.isEmpty() -> Text(
                text = stringResource(R.string.admin_browser_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(state.browserRows, key = { index, row -> index.toString() + "-" + row.hashCode() }) { _, row ->
                    val columns = state.browserColumns
                    val primaryCol = state.browserTitleColumn?.takeIf { it in columns }
                        ?: columns.firstOrNull()
                    val versionCol = "version".takeIf { it in columns }
                    val statusCol = "status".takeIf { it in columns }
                    val pillCol = versionCol ?: statusCol
                    val secondary = columns
                        .filter {
                            it != primaryCol && it != pillCol &&
                                it != "latitude" && it != "longitude"
                        }
                        .take(4)
                        .mapNotNull { col ->
                            val (text, isTimestamp) = formatBrowserListValue(row[col])
                            if (text.isBlank() || text == "\u2014") {
                                null
                            } else if (isTimestamp) {
                                text
                            } else {
                                "${humanizeColumnLabel(col)}: $text"
                            }
                        }
                        .take(3)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth().clickable { selectedRow = row },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (primaryCol != null) {
                                    Text(
                                        text = formatBrowserListValue(row[primaryCol]).first,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = if (primaryCol.contains("id", ignoreCase = true)) {
                                            FontFamily.Monospace
                                        } else {
                                            FontFamily.Default
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (secondary.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = secondary.joinToString(" \u00b7 "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            when {
                                versionCol != null -> StatusPill(
                                    text = "v" + jsonValueText(row[versionCol]),
                                )
                                statusCol != null -> StatusPill(
                                    text = jsonValueText(row[statusCol]),
                                )
                                else -> Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                if (state.browserHasMore) {
                    item {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.browserLoadingMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.browserLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.admin_logs_load_more))
                            }
                        }
                    }
                }
            }
        }
    }
    var shownRow by remember(table) { mutableStateOf(selectedRow) }
    SideEffect { if (selectedRow != null) shownRow = selectedRow }
    val effectiveRow = selectedRow ?: shownRow
    CourierModalBottomSheet(
        show = selectedRow != null,
        onDismissRequest = { selectedRow = null },
    ) {
        val row = effectiveRow ?: return@CourierModalBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = table,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.admin_browser_details),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { selectedRow = null }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.admin_browser_close),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.browserColumns.forEach { col ->
                    Column {
                        Text(
                            text = humanizeColumnLabel(col),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = androidx.compose.ui.unit.TextUnit(0.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        SelectionContainer {
                            Text(
                                text = jsonValueText(row[col]),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkToolsCard(
    state: AdminUiState,
    customers: StateFlow<List<CustomerEntity>>,
    clusters: StateFlow<List<ClusterWithCount>>,
    onRunGeocode: () -> Unit,
    onBulkDeleteCustomers: (List<String>) -> Unit,
    onBulkDeleteClusters: (List<String>) -> Unit,
    onBulkAssignCluster: (List<String>, String, Boolean) -> Unit,
) {
    val customerList by customers.collectAsStateWithLifecycle()
    val clusterList by clusters.collectAsStateWithLifecycle()
    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomerIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedClusterIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteCustomers by remember { mutableStateOf(false) }
    var confirmDeleteClusters by remember { mutableStateOf(false) }
    var showClusterPicker by remember { mutableStateOf(false) }

    val visibleCustomers = remember(customerList, customerQuery) {
        val q = customerQuery.trim().lowercase()
        customerList.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.id.lowercase().contains(q)
        }.take(50)
    }

    CourierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(title = stringResource(R.string.admin_bulk_title))

            Text(
                text = stringResource(R.string.admin_bulk_geocode_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRunGeocode,
                enabled = !state.isGeocoding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isGeocoding) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.admin_bulk_geocode_generic))
                }
            }

            Text(
                text = stringResource(R.string.admin_bulk_customers),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            CourierSearchField(
                value = customerQuery,
                onValueChange = { customerQuery = it },
                placeholder = stringResource(R.string.admin_bulk_search_customers),
                clearContentDescription = stringResource(R.string.cd_admin_clear_search),
                modifier = Modifier.fillMaxWidth(),
            )
            if (selectedCustomerIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.admin_bulk_selected, selectedCustomerIds.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { showClusterPicker = true }) {
                        Text(stringResource(R.string.admin_bulk_assign_cluster))
                    }
                    Button(
                        onClick = { confirmDeleteCustomers = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Text(stringResource(R.string.admin_bulk_delete))
                    }
                }
            }
            visibleCustomers.forEach { customer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedCustomerIds = if (customer.id in selectedCustomerIds) {
                                selectedCustomerIds - customer.id
                            } else {
                                selectedCustomerIds + customer.id
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = customer.id in selectedCustomerIds,
                        onCheckedChange = { checked ->
                            selectedCustomerIds = if (checked) {
                                selectedCustomerIds + customer.id
                            } else {
                                selectedCustomerIds - customer.id
                            }
                        },
                    )
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = customer.name.trim().firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = customer.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.admin_bulk_clusters),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            clusterList.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedClusterIds = if (entry.cluster.id in selectedClusterIds) {
                                selectedClusterIds - entry.cluster.id
                            } else {
                                selectedClusterIds + entry.cluster.id
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = entry.cluster.id in selectedClusterIds,
                        onCheckedChange = { checked ->
                            selectedClusterIds = if (checked) {
                                selectedClusterIds + entry.cluster.id
                            } else {
                                selectedClusterIds - entry.cluster.id
                            }
                        },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.cluster.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = entry.customerCount.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (selectedClusterIds.isNotEmpty()) {
                OutlinedButton(
                    onClick = { confirmDeleteClusters = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.admin_bulk_delete_clusters, selectedClusterIds.size),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    if (confirmDeleteCustomers) {
        AlertDialog(
            onDismissRequest = { confirmDeleteCustomers = false },
            title = { Text(stringResource(R.string.admin_bulk_delete)) },
            text = { Text(stringResource(R.string.admin_bulk_delete_customers_msg, selectedCustomerIds.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedCustomerIds.toList()
                        confirmDeleteCustomers = false
                        selectedCustomerIds = emptySet()
                        onBulkDeleteCustomers(ids)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.admin_bulk_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCustomers = false }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }
    if (confirmDeleteClusters) {
        AlertDialog(
            onDismissRequest = { confirmDeleteClusters = false },
            title = { Text(stringResource(R.string.admin_bulk_delete)) },
            text = { Text(stringResource(R.string.admin_bulk_delete_clusters_msg, selectedClusterIds.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedClusterIds.toList()
                        confirmDeleteClusters = false
                        selectedClusterIds = emptySet()
                        onBulkDeleteClusters(ids)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.admin_bulk_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteClusters = false }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }
    if (showClusterPicker) {
        var pickedClusterId by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showClusterPicker = false },
            title = { Text(stringResource(R.string.admin_bulk_assign_cluster)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (clusterList.isEmpty()) {
                        Text(
                            text = stringResource(R.string.admin_bulk_no_clusters),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    clusterList.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { pickedClusterId = entry.cluster.id },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(
                                selected = pickedClusterId == entry.cluster.id,
                                onClick = { pickedClusterId = entry.cluster.id },
                            )
                            Text(
                                text = entry.cluster.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        enabled = pickedClusterId != null,
                        onClick = {
                            val clusterId = pickedClusterId ?: return@TextButton
                            val ids = selectedCustomerIds.toList()
                            showClusterPicker = false
                            selectedCustomerIds = emptySet()
                            onBulkAssignCluster(ids, clusterId, true)
                        },
                    ) { Text(stringResource(R.string.admin_bulk_add)) }
                    TextButton(
                        enabled = pickedClusterId != null,
                        onClick = {
                            val clusterId = pickedClusterId ?: return@TextButton
                            val ids = selectedCustomerIds.toList()
                            showClusterPicker = false
                            selectedCustomerIds = emptySet()
                            onBulkAssignCluster(ids, clusterId, false)
                        },
                    ) { Text(stringResource(R.string.admin_bulk_remove)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showClusterPicker = false }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }
}

private val ADMIN_USER_ROLES = listOf("courier", "dispatcher", "hubmanager", "superadmin")

@Composable
private fun CreateUserDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String, password: String, role: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("courier") }
    val valid = name.isNotBlank() && email.contains("@") && password.length >= 8
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.admin_user_create)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.admin_user_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.admin_user_email)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.admin_user_password)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ADMIN_USER_ROLES.forEach { candidate ->
                        FilterChip(
                            selected = role == candidate,
                            onClick = { role = candidate },
                            label = { Text(candidate.uppercase(), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid && !busy,
                onClick = { onConfirm(name, email, password, role) },
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.admin_user_create))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
private fun RoleChangeDialog(
    user: AdminUserDto,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (role: String) -> Unit,
) {
    var role by remember(user.id) { mutableStateOf(user.role) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.admin_user_change_role)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = user.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                ADMIN_USER_ROLES.forEach { candidate ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { role = candidate },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected = role == candidate, onClick = { role = candidate })
                        Text(candidate.uppercase(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && role != user.role,
                onClick = { onConfirm(role) },
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.admin_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
private fun ResetPasswordDialog(
    user: AdminUserDto,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (password: String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.admin_user_reset_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.admin_user_reset_hint, user.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.admin_user_new_password)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.length >= 8 && !busy,
                onClick = { onConfirm(password) },
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.admin_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
private fun DeleteUserDialog(
    user: AdminUserDto,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var typed by remember { mutableStateOf("") }
    val matches = typed.trim() == user.name
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.admin_user_delete)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.admin_user_delete_msg, user.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = { Text(user.name) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = matches && !busy, onClick = onConfirm) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = stringResource(R.string.admin_user_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
private fun PruneLogsDialog(
    currentType: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (olderThanDays: Int) -> Unit,
) {
    var days by remember { mutableIntStateOf(90) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.admin_logs_prune)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.admin_logs_prune_msg, currentType),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 90, 365).forEach { candidate ->
                        FilterChip(
                            selected = days == candidate,
                            onClick = { days = candidate },
                            label = { Text(stringResource(R.string.admin_logs_prune_days, candidate)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { onConfirm(days) }) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = stringResource(R.string.admin_logs_prune),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}
