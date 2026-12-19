package com.anfaro.courier.feature.clusters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.ClusterRepository
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.SyncRepository
import com.anfaro.courier.core.database.dao.ClusterWithCount
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClustersUiState(
    val clusters: List<ClusterWithCount> = emptyList(),
)

data class ClusterDetailUiState(
    val cluster: ClusterWithCount,
    val members: List<CustomerEntity>,
)

data class ClusterEditorState(
    val clusterId: String? = null,
    val name: String = "",
    val notes: String = "",
    val isExisting: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ClustersViewModel @Inject constructor(
    private val clusterRepository: ClusterRepository,
    private val customerRepository: CustomerRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {
    private val _editorState = MutableStateFlow<ClusterEditorState?>(null)
    val editorState: StateFlow<ClusterEditorState?> = _editorState.asStateFlow()

    val uiState: StateFlow<ClustersUiState> = clusterRepository.observeClusters()
        .map { ClustersUiState(clusters = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ClustersUiState(),
        )

    private val viewingClusterId = MutableStateFlow<String?>(null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val detailState: StateFlow<ClusterDetailUiState?> = viewingClusterId
        .flatMapLatest { clusterId ->
            if (clusterId == null) {
                kotlinx.coroutines.flow.flowOf(null)
            } else {
                kotlinx.coroutines.flow.combine(
                    uiState,
                    customerRepository.observeCustomers("", clusterId),
                ) { clustersState, members ->
                    val cluster = clustersState.clusters.firstOrNull { it.cluster.id == clusterId }
                    if (cluster == null) null else ClusterDetailUiState(cluster, members)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun openClusterDetails(id: String) {
        viewingClusterId.value = id
    }

    fun closeClusterDetails() {
        viewingClusterId.value = null
    }

    val isSyncing: StateFlow<Boolean> = syncRepository.state
        .map { it.isSyncing }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun refreshSync() {
        viewModelScope.launch { syncRepository.sync(forceRepair = true) }
    }

    fun openNewCluster() {
        _editorState.value = ClusterEditorState()
    }

    fun openEditor(cluster: ClusterEntity) {
        _editorState.value = ClusterEditorState(
            clusterId = cluster.id,
            name = cluster.name,
            notes = cluster.notes.orEmpty(),
            isExisting = true,
        )
    }

    fun openEditorById(id: String) {
        val cluster = uiState.value.clusters.firstOrNull { it.cluster.id == id }?.cluster ?: return
        openEditor(cluster)
    }

    fun onNameChange(value: String) {
        _editorState.update { it?.copy(name = value, error = null) }
    }

    fun onNotesChange(value: String) {
        _editorState.update { it?.copy(notes = value, error = null) }
    }

    fun dismissEditor() {
        if (_editorState.value?.isSaving == true) return
        _editorState.value = null
    }

    fun save() {
        val current = _editorState.value ?: return
        if (current.isSaving) return
        if (current.name.isBlank()) {
            _editorState.value = current.copy(error = "Cluster name is required")
            return
        }
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true, error = null) }
            val result = clusterRepository.save(
                id = current.clusterId,
                name = current.name,
                notes = current.notes,
            )
            result.onSuccess {
                _editorState.value = null
            }
            result.onFailure { error ->
                _editorState.update {
                    it?.copy(
                        isSaving = false,
                        error = error.message ?: "Unable to save cluster",
                    )
                }
            }
        }
    }

    fun delete(id: String) {
        if (_editorState.value?.isSaving == true) return
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true, error = null) }
            val result = clusterRepository.delete(id)
            result.onSuccess {
                if (_editorState.value?.clusterId == id) {
                    _editorState.value = null
                }
            }
            result.onFailure { error ->
                _editorState.update {
                    it?.copy(
                        isSaving = false,
                        error = error.message ?: "Unable to delete cluster",
                    )
                }
            }
        }
    }
}
