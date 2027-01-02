package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.sync.SyncEngine
import com.anfaro.courier.core.network.isTimeoutFailure
import com.anfaro.courier.core.network.isUnknownHostFailure
import com.anfaro.courier.core.data.sync.SyncSummary
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.SyncStateDao
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class SyncUiState(
    val isSyncing: Boolean = false,
    val phase: com.anfaro.courier.core.data.sync.SyncPhase = com.anfaro.courier.core.data.sync.SyncPhase.IDLE,
    val lastSummary: SyncSummary? = null,
    val error: String? = null,
)

@Singleton
class SyncRepository @Inject constructor(
    private val syncEngine: SyncEngine,
    private val outboxDao: OutboxDao,
    syncStateDao: SyncStateDao,
    private val sessionStore: com.anfaro.courier.core.data.auth.SessionStore,
    private val connectionDiagnostics: com.anfaro.courier.core.network.ConnectionDiagnostics,
    private val apiConfig: com.anfaro.courier.core.network.ApiConfig,
) {
    private val _state = MutableStateFlow(SyncUiState())
    val state: StateFlow<SyncUiState> = _state.asStateFlow()

    private val phaseScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
    )

    init {
        phaseScope.launch {
            syncEngine.phase.collect { phase ->
                _state.update { it.copy(phase = phase) }
            }
        }
    }

    companion object {
        const val SYNC_TIMEOUT_ERROR = "SYNC_TIMEOUT"
        const val SYNC_DNS_ERROR = "SYNC_DNS"
    }

    val pendingCount: Flow<Int> = outboxDao.observePendingCount()

    /** Pending mutations grouped by raw type (Settings sync-card breakdown). */
    val pendingByType: Flow<List<com.anfaro.courier.core.database.dao.PendingTypeCount>> =
        outboxDao.observePendingCountsByType()

    /** Raw pending mutations (oldest first) for per-item labels in Settings. */
    val pendingMutations: Flow<List<OutboxMutationEntity>> = outboxDao.observePending()

    // Issues = terminal FAILED/CONFLICT items plus photo uploads that have
    // failed at least once but remain PENDING for retry (otherwise photo
    // failures are invisible in the UI).
    val issues: Flow<List<OutboxMutationEntity>> = kotlinx.coroutines.flow.combine(
        outboxDao.observeIssues(),
        outboxDao.observePending(),
    ) { terminal, pending ->
        (terminal + pending.filter {
            it.type == HousePhotoRepository.PHOTO_UPLOAD_TYPE && it.attempts > 0
        }).sortedByDescending { it.updatedAt }
    }

    val issueCount: Flow<Int> = issues.map { it.size }
    val cursor: Flow<Long?> = syncStateDao.observe(SyncEngine.KEY_CURSOR).map { it?.toLongOrNull() }
    val lastSyncAt: Flow<Long?> = syncStateDao.observe(SyncEngine.KEY_LAST_SYNC_AT).map { it?.toLongOrNull() }

    /** Active session base URL (or the compiled default when signed out). */
    val serverBaseUrl: String
        get() = sessionStore.session.value?.baseUrl ?: apiConfig.defaultBaseUrl

    suspend fun testConnection(): com.anfaro.courier.core.network.ConnectionTestResult =
        connectionDiagnostics.test(serverBaseUrl)

    private fun isTimeoutError(e: Exception): Boolean = e.isTimeoutFailure()

    suspend fun sync(fullPull: Boolean = false, forceRepair: Boolean = false): Result<SyncSummary> {
        if (_state.value.isSyncing) {
            return Result.failure(IllegalStateException("Sync already in progress"))
        }
        _state.update { it.copy(isSyncing = true, error = null) }
        return try {
            val summary = syncEngine.sync(fullPull, forceRepair)
            _state.update {
                it.copy(isSyncing = false, lastSummary = summary, error = null)
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            _state.update { it.copy(isSyncing = false) }
            throw e
        } catch (e: Exception) {
            val kind = when {
                e.isUnknownHostFailure() -> SYNC_DNS_ERROR
                isTimeoutError(e) -> SYNC_TIMEOUT_ERROR
                else -> null
            }
            _state.update {
                it.copy(
                    isSyncing = false,
                    error = kind ?: (e.message ?: "Sync failed"),
                )
            }
            Result.failure(e)
        }
    }
}
