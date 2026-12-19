package com.anfaro.courier.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.AdminRepository
import com.anfaro.courier.core.data.repository.RestorePreview
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.data.repository.customersCsvToRows
import com.anfaro.courier.core.data.repository.parseCsv
import com.anfaro.courier.core.network.model.AdminLogEntryDto
import com.anfaro.courier.core.network.model.AdminUserDto
import com.anfaro.courier.core.network.model.DatabaseTableStatDto
import com.anfaro.courier.core.network.model.HealthStatDto
import com.anfaro.courier.core.network.model.LogStatsResponse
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
    val message: String? = null,
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val adminRepository: AdminRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {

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

    private companion object {
        const val LOG_PAGE_SIZE = 50
    }
}
