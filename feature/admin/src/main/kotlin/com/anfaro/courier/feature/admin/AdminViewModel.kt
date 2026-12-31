package com.anfaro.courier.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.AdminRepository
import com.anfaro.courier.core.data.repository.RestorePreview
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.data.repository.customersCsvToRows
import com.anfaro.courier.core.data.repository.parseCsv
import com.anfaro.courier.core.data.repository.ClusterRepository
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.database.dao.ClusterWithCount
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.network.model.AdminLogEntryDto
import com.anfaro.courier.core.network.model.AdminUserDto
import com.anfaro.courier.core.network.model.DatabaseTableStatDto
import com.anfaro.courier.core.network.model.HealthStatDto
import com.anfaro.courier.core.network.model.LogStatsResponse
import com.anfaro.courier.core.network.model.SyncInspectorResponse
import com.anfaro.courier.core.network.model.SyncRecentEntryDto
import kotlinx.serialization.json.JsonObject
import com.anfaro.courier.core.network.model.UserPerformanceResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminUiState(
    val isSuperAdmin: Boolean = false,
    val isLoading: Boolean = false,
    val healthStats: List<HealthStatDto> = emptyList(),
    val pingMs: Long? = null,
    val users: List<AdminUserDto> = emptyList(),
    val usersLoading: Boolean = false,
    val usersError: String? = null,
    val selectedUserId: String? = null,
    val performance: UserPerformanceResponse? = null,
    val performanceLoading: Boolean = false,
    val performanceError: String? = null,
    val dbTables: List<DatabaseTableStatDto> = emptyList(),
    val dbTotalRows: Long = 0,
    val dbLoading: Boolean = false,
    val runningMaintenanceKey: String? = null,
    val logStats: LogStatsResponse? = null,
    val logType: String = "activity",
    val logQuery: String = "",
    val logEntries: List<AdminLogEntryDto> = emptyList(),
    val logsLoading: Boolean = false,
    val logsLoadingMore: Boolean = false,
    val logsHasMore: Boolean = false,
    val importHeaders: List<String> = emptyList(),
    val importPreviewRows: List<List<String>> = emptyList(),
    val importRowCount: Int = 0,
    val isImporting: Boolean = false,
    val isBackupDownloading: Boolean = false,
    val restorePreview: RestorePreview? = null,
    val isRestoring: Boolean = false,
    val isWiping: Boolean = false,
    val isPruningLogs: Boolean = false,
    val isGeocoding: Boolean = false,
    val userActionLoading: Boolean = false,
    val browserTable: String? = null,
    val browserColumns: List<String> = emptyList(),
    val browserTitleColumn: String? = null,
    val browserRows: List<JsonObject> = emptyList(),
    val browserTotal: Long = 0,
    val browserHasMore: Boolean = false,
    val browserLoading: Boolean = false,
    val browserLoadingMore: Boolean = false,
    val browserQuery: String = "",
    val syncInspector: SyncInspectorResponse? = null,
    val syncRecentRows: List<SyncRecentEntryDto> = emptyList(),
    val syncLoading: Boolean = false,
    val syncLoadingMore: Boolean = false,
    val syncHasMore: Boolean = false,
    val message: String? = null,
)

/** True when [targetId] (role superadmin) is the only superadmin in [users]. */
internal fun isSoleSuperAdmin(users: List<AdminUserDto>, targetId: String): Boolean {
    val target = users.firstOrNull { it.id == targetId } ?: return false
    if (target.role != "superadmin") return false
    return users.count { it.role == "superadmin" } <= 1
}

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val adminRepository: AdminRepository,
    private val syncRepository: SyncRepository,
    customerRepository: CustomerRepository,
    clusterRepository: ClusterRepository,
) : ViewModel() {

    /** Local (Room) lists feeding the bulk-tools pickers. */
    val bulkCustomers: StateFlow<List<CustomerEntity>> =
        customerRepository.observeCustomers("", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val bulkClusters: StateFlow<List<ClusterWithCount>> =
        clusterRepository.observeClusters()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    val isSuperAdmin: StateFlow<Boolean> = adminRepository.isSuperAdmin
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private var importCsvText: String? = null
    private var logsPage = 0

    init {
        viewModelScope.launch {
            adminRepository.isSuperAdmin.distinctUntilChanged().collect { superAdmin ->
                _state.update { it.copy(isSuperAdmin = superAdmin) }
                if (superAdmin) {
                    refreshAll()
                }
            }
        }
    }

    fun refreshAll() {
        loadHealth()
        loadUsers()
        loadDatabase()
        loadLogStats()
        loadLogs(reset = true)
        loadSyncInspector(reset = true)
    }

    fun createUser(name: String, email: String, password: String, role: String) {
        if (_state.value.userActionLoading) return
        _state.update { it.copy(userActionLoading = true) }
        viewModelScope.launch {
            adminRepository.createUser(name.trim(), email.trim(), password, role)
                .onSuccess { message ->
                    _state.update { it.copy(userActionLoading = false, message = message) }
                    loadUsers()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(userActionLoading = false, message = error.message ?: "Create user failed")
                    }
                }
        }
    }

    fun updateUserRole(userId: String, role: String) {
        if (_state.value.userActionLoading) return
        _state.update { it.copy(userActionLoading = true) }
        viewModelScope.launch {
            adminRepository.updateUserRole(userId, role)
                .onSuccess { message ->
                    _state.update { it.copy(userActionLoading = false, message = message) }
                    loadUsers()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(userActionLoading = false, message = error.message ?: "Update failed")
                    }
                }
        }
    }

    fun resetUserPassword(userId: String, password: String) {
        if (_state.value.userActionLoading) return
        _state.update { it.copy(userActionLoading = true) }
        viewModelScope.launch {
            adminRepository.resetUserPassword(userId, password)
                .onSuccess { message ->
                    _state.update { it.copy(userActionLoading = false, message = message) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(userActionLoading = false, message = error.message ?: "Password reset failed")
                    }
                }
        }
    }

    fun deleteManagedUser(userId: String) {
        if (_state.value.userActionLoading) return
        _state.update { it.copy(userActionLoading = true) }
        viewModelScope.launch {
            adminRepository.deleteUser(userId)
                .onSuccess { message ->
                    _state.update { current ->
                        current.copy(
                            userActionLoading = false,
                            message = message,
                            selectedUserId = if (current.selectedUserId == userId) null else current.selectedUserId,
                            performance = if (current.selectedUserId == userId) null else current.performance,
                        )
                    }
                    loadUsers()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(userActionLoading = false, message = error.message ?: "Delete failed")
                    }
                }
        }
    }

    fun pruneLogs(type: String, olderThanDays: Int) {
        if (_state.value.isPruningLogs) return
        _state.update { it.copy(isPruningLogs = true) }
        viewModelScope.launch {
            adminRepository.pruneLogs(type, olderThanDays)
                .onSuccess { message ->
                    _state.update { it.copy(isPruningLogs = false, message = message) }
                    loadLogStats()
                    loadLogs(reset = true)
                    loadDatabase()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isPruningLogs = false, message = error.message ?: "Prune failed")
                    }
                }
        }
    }

    fun exportTableCsv(table: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch { onResult(adminRepository.exportTableCsv(table)) }
    }

    // --- Table browser -------------------------------------------------

    fun openTableBrowser(table: String) {
        _state.update {
            it.copy(
                browserTable = table,
                browserColumns = emptyList(),
                browserTitleColumn = null,
                browserRows = emptyList(),
                browserTotal = 0,
                browserHasMore = false,
                browserQuery = "",
            )
        }
        loadBrowser(reset = true)
    }

    fun closeTableBrowser() {
        _state.update { it.copy(browserTable = null) }
    }

    fun setBrowserQuery(value: String) {
        _state.update { it.copy(browserQuery = value) }
    }

    fun loadBrowser(reset: Boolean) {
        val current = _state.value
        val table = current.browserTable ?: return
        if (current.browserLoading || current.browserLoadingMore) return
        val page = if (reset) 0 else browserPage + 1
        _state.update {
            it.copy(
                browserLoading = reset,
                browserLoadingMore = !reset,
                browserRows = if (reset) emptyList() else it.browserRows,
            )
        }
        viewModelScope.launch {
            adminRepository.tableBrowser(table, page, BROWSER_PAGE_SIZE, current.browserQuery.trim())
                .onSuccess { response ->
                    browserPage = response.page
                    _state.update { state ->
                        state.copy(
                            browserLoading = false,
                            browserLoadingMore = false,
                            browserColumns = response.columns,
                            browserTitleColumn = response.titleColumn?.takeIf { it in response.columns },
                            browserRows = if (reset) response.rows else state.browserRows + response.rows,
                            browserTotal = response.total,
                            browserHasMore = response.hasMore,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            browserLoading = false,
                            browserLoadingMore = false,
                            message = error.message ?: "Failed to load table rows",
                        )
                    }
                }
        }
    }

    // --- Sync inspector --------------------------------------------------

    private var syncPage = 0

    fun loadSyncInspector(reset: Boolean) {
        val current = _state.value
        if (current.syncLoading || current.syncLoadingMore) return
        val page = if (reset) 0 else syncPage + 1
        _state.update {
            it.copy(
                syncLoading = reset,
                syncLoadingMore = !reset,
                syncRecentRows = if (reset) emptyList() else it.syncRecentRows,
            )
        }
        viewModelScope.launch {
            adminRepository.syncInspector(page, SYNC_PAGE_SIZE)
                .onSuccess { response ->
                    syncPage = response.recent.page
                    _state.update { state ->
                        state.copy(
                            syncLoading = false,
                            syncLoadingMore = false,
                            syncInspector = response,
                            syncRecentRows = if (reset) response.recent.rows else state.syncRecentRows + response.recent.rows,
                            syncHasMore = response.recent.hasMore,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            syncLoading = false,
                            syncLoadingMore = false,
                            message = if (reset) error.message ?: "Failed to load sync inspector" else it.message,
                        )
                    }
                }
        }
    }

    // --- Bulk tools ------------------------------------------------------

    fun runGeocodeBatch(limit: Int = 25) {
        if (_state.value.isGeocoding) return
        _state.update { it.copy(isGeocoding = true) }
        viewModelScope.launch {
            adminRepository.geocodeMissing(limit)
                .onSuccess { message ->
                    _state.update { it.copy(isGeocoding = false, message = message) }
                    syncRepository.sync(fullPull = false, forceRepair = true)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isGeocoding = false, message = error.message ?: "Geocoding failed")
                    }
                }
        }
    }

    fun bulkDeleteCustomers(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            adminRepository.bulkDeleteCustomers(ids)
                .onSuccess { message ->
                    _state.update { it.copy(message = message) }
                    syncRepository.sync(fullPull = false, forceRepair = true)
                    loadDatabase()
                }
                .onFailure { error ->
                    _state.update { it.copy(message = error.message ?: "Bulk delete failed") }
                }
        }
    }

    fun bulkDeleteClusters(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            adminRepository.bulkDeleteClusters(ids)
                .onSuccess { message ->
                    _state.update { it.copy(message = message) }
                    syncRepository.sync(fullPull = false, forceRepair = true)
                    loadDatabase()
                }
                .onFailure { error ->
                    _state.update { it.copy(message = error.message ?: "Bulk delete failed") }
                }
    }
    }

    fun bulkAssignCluster(customerIds: List<String>, clusterId: String, add: Boolean) {
        if (customerIds.isEmpty()) return
        viewModelScope.launch {
            adminRepository.bulkAssignCluster(customerIds, clusterId, add)
                .onSuccess { message ->
                    _state.update { it.copy(message = message) }
                    syncRepository.sync(fullPull = false, forceRepair = true)
                }
                .onFailure { error ->
                    _state.update { it.copy(message = error.message ?: "Bulk cluster update failed") }
                }
        }
    }

    /** Predictive-back dismissal for stacked Admin sub-screens. */
    fun closeTopAdminScreen() {
        when {
            _state.value.browserTable != null -> closeTableBrowser()
            _state.value.selectedUserId != null -> closeUser()
        }
    }

    fun dismissMessage() {
        _state.update { it.copy(message = null) }
    }

    fun showMessage(message: String) {
        _state.update { it.copy(message = message) }
    }

    private fun loadHealth() {
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            adminRepository.health()
                .onSuccess { response ->
                    _state.update {
                        it.copy(
                            healthStats = response.stats,
                            pingMs = System.currentTimeMillis() - startedAt,
                        )
                    }
                }
                .onFailure {
                    _state.update { current -> current.copy(pingMs = -1L) }
                }
        }
    }

    fun loadUsers() {
        _state.update { it.copy(usersLoading = true, usersError = null) }
        viewModelScope.launch {
            adminRepository.listUsers()
                .onSuccess { response ->
                    _state.update { it.copy(usersLoading = false, users = response.users) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(usersLoading = false, usersError = error.message ?: "Failed to load users")
                    }
                }
        }
    }

    fun openUser(userId: String) {
        _state.update {
            it.copy(
                selectedUserId = userId,
                performance = null,
                performanceLoading = true,
                performanceError = null,
            )
        }
        viewModelScope.launch {
            adminRepository.userPerformance(userId)
                .onSuccess { response ->
                    _state.update { it.copy(performanceLoading = false, performance = response) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            performanceLoading = false,
                            performanceError = error.message ?: "Failed to load performance",
                        )
                    }
                }
        }
    }

    fun closeUser() {
        _state.update {
            it.copy(selectedUserId = null, performance = null, performanceError = null)
        }
    }

    fun loadDatabase() {
        _state.update { it.copy(dbLoading = true) }
        viewModelScope.launch {
            adminRepository.databaseStats()
                .onSuccess { response ->
                    _state.update {
                        it.copy(
                            dbLoading = false,
                            dbTables = response.tables,
                            dbTotalRows = response.totalRows,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(dbLoading = false, message = error.message ?: "Failed to load database stats")
                    }
                }
        }
    }

    fun runMaintenance(action: String, table: String? = null) {
        val key = action + (table ?: "")
        if (_state.value.runningMaintenanceKey != null) return
        _state.update { it.copy(runningMaintenanceKey = key) }
        viewModelScope.launch {
            adminRepository.maintenance(action, table)
                .onSuccess { message ->
                    _state.update { it.copy(runningMaintenanceKey = null, message = message) }
                    loadDatabase()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            runningMaintenanceKey = null,
                            message = error.message ?: "Maintenance failed",
                        )
                    }
                }
        }
    }

    fun loadLogStats() {
        viewModelScope.launch {
            adminRepository.logStats()
                .onSuccess { response ->
                    _state.update { it.copy(logStats = response) }
                }
                .onFailure {
                    // Stats are decorative; the log list itself surfaces errors.
                }
        }
    }

    fun setLogType(type: String) {
        if (_state.value.logType == type) return
        _state.update { it.copy(logType = type) }
        loadLogs(reset = true)
    }

    fun setLogQuery(value: String) {
        _state.update { it.copy(logQuery = value) }
    }

    fun loadLogs(reset: Boolean) {
        val current = _state.value
        if (current.logsLoading || current.logsLoadingMore) return
        val page = if (reset) 0 else logsPage + 1
        _state.update {
            it.copy(
                logsLoading = reset,
                logsLoadingMore = !reset,
                logEntries = if (reset) emptyList() else it.logEntries,
            )
        }
        viewModelScope.launch {
            adminRepository.logs(
                type = current.logType,
                query = current.logQuery.trim(),
                page = page,
                pageSize = LOG_PAGE_SIZE,
            ).onSuccess { response ->
                logsPage = response.page
                _state.update { state ->
                    state.copy(
                        logsLoading = false,
                        logsLoadingMore = false,
                        logEntries = if (reset) response.logs else state.logEntries + response.logs,
                        logsHasMore = response.hasMore,
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        logsLoading = false,
                        logsLoadingMore = false,
                        message = error.message ?: "Failed to load logs",
                    )
                }
            }
        }
    }

    fun exportCustomersCsv(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(adminRepository.exportCustomersCsv())
        }
    }

    fun exportClustersCsv(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(adminRepository.exportClustersCsv())
        }
    }

    fun prepareImport(text: String) {
        val parsed = customersCsvToRows(text)
        parsed.onFailure { error ->
            importCsvText = null
            _state.update {
                it.copy(
                    importHeaders = emptyList(),
                    importPreviewRows = emptyList(),
                    importRowCount = 0,
                    message = error.message ?: "Invalid CSV file",
                )
            }
            return
        }
        val rows = parsed.getOrThrow()
        val allRows = parseCsv(text)
        val headers = allRows.firstOrNull().orEmpty()
        importCsvText = text
        _state.update {
            it.copy(
                importHeaders = headers,
                importPreviewRows = allRows.drop(1).take(5),
                importRowCount = rows.size,
                message = "Parsed ${rows.size} rows",
            )
        }
    }

    fun clearImport() {
        importCsvText = null
        _state.update {
            it.copy(
                importHeaders = emptyList(),
                importPreviewRows = emptyList(),
                importRowCount = 0,
            )
        }
    }

    fun importCustomers() {
        val text = importCsvText ?: run {
            _state.update { it.copy(message = "Select a CSV file first") }
            return
        }
        if (_state.value.isImporting) return
        _state.update { it.copy(isImporting = true) }
        viewModelScope.launch {
            adminRepository.importCustomersCsv(text)
                .onSuccess { message ->
                    importCsvText = null
                    _state.update {
                        it.copy(
                            isImporting = false,
                            importHeaders = emptyList(),
                            importPreviewRows = emptyList(),
                            importRowCount = 0,
                            message = message,
                        )
                    }
                    syncRepository.sync(fullPull = false, forceRepair = true)
                    loadUsers()
                    loadDatabase()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isImporting = false, message = error.message ?: "Import failed")
                    }
                }
        }
    }

    fun downloadBackup(onResult: (Result<ByteArray>) -> Unit) {
        if (_state.value.isBackupDownloading) return
        _state.update { it.copy(isBackupDownloading = true) }
        viewModelScope.launch {
            val result = adminRepository.downloadBackup()
            _state.update { it.copy(isBackupDownloading = false) }
            onResult(result)
        }
    }

    fun prepareRestore(bytes: ByteArray) {
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                adminRepository.prepareRestore(bytes)
            }
            result.onSuccess { preview ->
                _state.update { it.copy(restorePreview = preview) }
            }.onFailure { error ->
                _state.update { it.copy(message = error.message ?: "Invalid backup file") }
            }
        }
    }

    fun dismissRestorePreview() {
        if (_state.value.isRestoring) return
        _state.update { it.copy(restorePreview = null) }
    }

    fun confirmRestore(truncate: Boolean) {
        val preview = _state.value.restorePreview ?: return
        if (_state.value.isRestoring) return
        _state.update { it.copy(isRestoring = true) }
        viewModelScope.launch {
            adminRepository.restoreBackup(preview, truncate)
                .onSuccess { message ->
                    _state.update {
                        it.copy(isRestoring = false, restorePreview = null, message = message)
                    }
                    // Restore does not emit per-row sync changes; rebuild local
                    // data from a full server snapshot.
                    syncRepository.sync(fullPull = true, forceRepair = true)
                    refreshAll()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isRestoring = false, message = error.message ?: "Restore failed")
                    }
                }
        }
    }

    fun wipeData() {
        if (_state.value.isWiping) return
        _state.update { it.copy(isWiping = true) }
        viewModelScope.launch {
            adminRepository.wipeData()
                .onSuccess { message ->
                    _state.update { it.copy(isWiping = false, message = message) }
                    syncRepository.sync(fullPull = true, forceRepair = true)
                    refreshAll()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isWiping = false, message = error.message ?: "Wipe failed")
                    }
                }
        }
    }

    private var browserPage = 0

    private companion object {
        const val LOG_PAGE_SIZE = 50
        const val BROWSER_PAGE_SIZE = 50
        const val SYNC_PAGE_SIZE = 50
    }
}
