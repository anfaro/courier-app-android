package com.anfaro.courier.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.update.AvailableUpdate
import com.anfaro.courier.core.data.update.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpdateUiState(
    val currentVersion: String = "",
    val isDebugBuild: Boolean = false,
    val isChecking: Boolean = false,
    val available: AvailableUpdate? = null,
    val isUpToDate: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float? = null,
    val error: String? = null,
    val cachedBytes: Long = 0L,
)

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val updateRepository: UpdateRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UpdateUiState(
            currentVersion = updateRepository.currentVersion,
            isDebugBuild = updateRepository.isDebugBuild,
            cachedBytes = updateRepository.cachedSizeBytes(),
        ),
    )

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            updateRepository.pruneInstalledUpdates()
            _uiState.update { it.copy(cachedBytes = updateRepository.cachedSizeBytes()) }
        }
    }

    fun removeCachedUpdate() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            updateRepository.deleteCachedUpdates()
            _uiState.update { it.copy(cachedBytes = 0L) }
        }
    }
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    /** Startup check: throttled to once per day and suppressed for dismissed versions. */
    fun checkOnStartup() {
        if (!updateRepository.canAutoCheck()) return
        check(suppressDismissed = true)
    }

    fun checkManually() {
        check(suppressDismissed = false)
    }

    private fun check(suppressDismissed: Boolean) {
        if (_uiState.value.isChecking || _uiState.value.isDebugBuild) return
        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, error = null) }
            updateRepository.checkForUpdate(force = true)
                .onSuccess { update ->
                    val visible = update?.takeUnless {
                        suppressDismissed && updateRepository.dismissedTag() == it.tag
                    }
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            available = visible,
                            isUpToDate = update == null,
                            error = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isChecking = false, error = error.message ?: "Update check failed")
                    }
                }
        }
    }

    fun dismiss(tag: String) {
        updateRepository.dismiss(tag)
        _uiState.update { if (it.available?.tag == tag) it.copy(available = null) else it }
    }

    fun downloadAndInstall() {
        val update = _uiState.value.available ?: return
        if (_uiState.value.isDownloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, downloadProgress = null, error = null) }
            updateRepository.download(update) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = null,
                        cachedBytes = updateRepository.cachedSizeBytes(),
                    )
                }
                updateRepository.install(file)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = null,
                        error = error.message ?: "Download failed",
                    )
                }
            }
        }
    }
}
