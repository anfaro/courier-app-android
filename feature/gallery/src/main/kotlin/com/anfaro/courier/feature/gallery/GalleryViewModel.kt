package com.anfaro.courier.feature.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.CustomerRepository
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.HousePhotoRepository
import com.anfaro.courier.core.data.util.StagedPhotos
import com.anfaro.courier.core.database.entity.CustomerEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryCustomerItem(
    val customer: CustomerEntity,
    val photos: List<String>,
)

data class GalleryAnalytics(
    val total: Int = 0,
    val withPhotos: Int = 0,
    val brokenUrls: Int = 0,
    val noPhotos: Int = 0,
)

/**
 * Mirrors the backend `/api/gallery/analytics` SQL counts using locally
 * synced customer rows, so the gallery works fully offline.
 */
internal fun computeGalleryAnalytics(customers: List<CustomerEntity>): GalleryAnalytics {
    var withPhotos = 0
    var brokenUrls = 0
    var noPhotos = 0
    for (customer in customers) {
        val valid = customer.validHousePictureUrl
        val hasStoredPhoto = customer.housePictureUrl != null ||
            !customer.housePicturesJson.isNullOrBlank()
        when {
            valid == true -> withPhotos++
            valid == false || (valid == null && hasStoredPhoto) -> brokenUrls++
        }
        if (!hasStoredPhoto) noPhotos++
    }
    return GalleryAnalytics(
        total = customers.size,
        withPhotos = withPhotos,
        brokenUrls = brokenUrls,
        noPhotos = noPhotos,
    )
}

internal fun hasStoredPhoto(customer: CustomerEntity): Boolean =
    customer.housePictureUrl != null || !customer.housePicturesJson.isNullOrBlank()

internal fun matchesPhotoFilter(item: GalleryCustomerItem, filter: GalleryPhotoFilter): Boolean =
    when (filter) {
        GalleryPhotoFilter.ALL -> true
        GalleryPhotoFilter.WITH_PHOTO -> item.photos.isNotEmpty()
        GalleryPhotoFilter.NO_PHOTO -> !hasStoredPhoto(item.customer)
        GalleryPhotoFilter.BROKEN_ONLY -> item.photos.isEmpty() && hasStoredPhoto(item.customer)
    }

private val GALLERY_ASPECT_RATIOS = listOf(3f / 4f, 1f, 4f / 5f, 3f / 5f, 9f / 16f)

/** Stable per-customer aspect ratio (width/height), matching the web gallery. */
internal fun galleryAspectRatio(id: String): Float {
    var hash = 0
    for (char in id) {
        hash = (hash * 31 + char.code)
    }
    val unsigned = hash.toUInt()
    return GALLERY_ASPECT_RATIOS[(unsigned % GALLERY_ASPECT_RATIOS.size.toUInt()).toInt()]
}

enum class GalleryPhotoFilter { ALL, WITH_PHOTO, NO_PHOTO, BROKEN_ONLY }

data class GalleryUiState(
    val query: String = "",
    val photoFilter: GalleryPhotoFilter = GalleryPhotoFilter.ALL,
    val items: List<GalleryCustomerItem> = emptyList(),
    val editorItems: List<GalleryCustomerItem> = emptyList(),
    val analytics: GalleryAnalytics = GalleryAnalytics(),
    val gridColumns: Int = 2,
    val activeCustomerId: String? = null,
    val showEditor: Boolean = false,
    val editingCustomerId: String? = null,
    val draftPhotos: List<String> = emptyList(),
    val isUploading: Boolean = false,
    val isSavingEditor: Boolean = false,
    val message: String? = null,
    val isLoading: Boolean = true,
) {
    val activeItem: GalleryCustomerItem?
        get() = items.firstOrNull { it.customer.id == activeCustomerId }
            ?: editorItems.firstOrNull { it.customer.id == activeCustomerId }

    val editingItem: GalleryCustomerItem?
        get() = editorItems.firstOrNull { it.customer.id == editingCustomerId }
            ?: items.firstOrNull { it.customer.id == editingCustomerId }
}

private data class GalleryLocalState(
    val query: String = "",
    val photoFilter: GalleryPhotoFilter = GalleryPhotoFilter.ALL,
    val gridColumns: Int = 2,
    val activeCustomerId: String? = null,
    val showEditor: Boolean = false,
    val editingCustomerId: String? = null,
    val draftPhotos: List<String> = emptyList(),
    val isUploading: Boolean = false,
    val isSavingEditor: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    private val housePhotoRepository: HousePhotoRepository,
) : ViewModel() {

    private val localState = MutableStateFlow(GalleryLocalState())

    val uiState: StateFlow<GalleryUiState> = combine(
        customerRepository.observeCustomers("", null),
        localState,
    ) { customers, local ->
        val query = local.query.trim().lowercase()
        // observeCustomers already excludes system buckets centrally;
        // filter again here so gallery surfaces can never leak them.
        val visibleCustomers = customers.filterNot { SystemCustomers.isSystemCustomer(it) }
        val allItems = visibleCustomers.map { customer ->
            GalleryCustomerItem(
                customer = customer,
                photos = housePhotoRepository.displayPhotoUrls(customer),
            )
        }
        val matchesQuery: (GalleryCustomerItem) -> Boolean = { item ->
            query.isEmpty() || item.customer.name.lowercase().contains(query)
        }
        GalleryUiState(
            query = local.query,
            photoFilter = local.photoFilter,
            items = allItems.filter { it.photos.isNotEmpty() && matchesQuery(it) },
            editorItems = allItems
                .filter(matchesQuery)
                .filter { matchesPhotoFilter(it, local.photoFilter) },
            analytics = computeGalleryAnalytics(visibleCustomers),
            gridColumns = local.gridColumns,
            activeCustomerId = local.activeCustomerId,
            showEditor = local.showEditor,
            editingCustomerId = local.editingCustomerId,
            draftPhotos = local.draftPhotos,
            isUploading = local.isUploading,
            isSavingEditor = local.isSavingEditor,
            message = local.message,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GalleryUiState(),
    )

    fun onQueryChange(value: String) {
        localState.update { it.copy(query = value) }
    }

    fun setPhotoFilter(filter: GalleryPhotoFilter) {
        localState.update { it.copy(photoFilter = filter) }
    }

    fun setGridColumns(columns: Int) {
        localState.update { it.copy(gridColumns = columns.coerceIn(1, 3)) }
    }

    fun openDetail(customerId: String) {
        localState.update { it.copy(activeCustomerId = customerId) }
    }

    fun closeDetail() {
        localState.update { it.copy(activeCustomerId = null) }
    }

    fun deleteActiveImage(url: String) {
        val customerId = localState.value.activeCustomerId ?: return
        viewModelScope.launch {
            val result = housePhotoRepository.removeHousePicture(customerId, url)
            result.onSuccess {
                val updated = customerRepository.getCustomer(customerId)
                val remaining = updated?.let { housePhotoRepository.displayPhotoUrls(it) }.orEmpty()
                localState.update { current ->
                    current.copy(
                        message = "Image deleted",
                        activeCustomerId = if (remaining.isEmpty()) null else current.activeCustomerId,
                    )
                }
            }.onFailure { error ->
                localState.update {
                    it.copy(message = error.message ?: "Failed to delete image")
                }
            }
        }
    }

    fun openEditorHome() {
        localState.update {
            it.copy(showEditor = true, editingCustomerId = null, draftPhotos = emptyList(), query = "")
        }
    }

    fun closeEditorHome() {
        localState.update {
            it.copy(showEditor = false, editingCustomerId = null, draftPhotos = emptyList())
        }
    }

    fun openEditorFor(customerId: String) {
        val item = uiState.value.editorItems.firstOrNull { it.customer.id == customerId }
            ?: uiState.value.items.firstOrNull { it.customer.id == customerId }
        localState.update {
            it.copy(
                editingCustomerId = customerId,
                draftPhotos = item?.photos.orEmpty(),
            )
        }
        viewModelScope.launch {
            val pending = housePhotoRepository.pendingStagedPhotos(customerId)
            val existingPhotos = item?.photos.orEmpty()
            val draft = existingPhotos + pending.filter { it !in existingPhotos }
            housePhotoRepository.cleanupOrphanedStaged(draft)
            localState.update { current ->
                if (current.editingCustomerId == customerId) {
                    current.copy(draftPhotos = draft)
                } else {
                    current
                }
            }
        }
    }

    fun closeEditorFor() {
        if (localState.value.isSavingEditor || localState.value.isUploading) return
        localState.update { it.copy(editingCustomerId = null, draftPhotos = emptyList()) }
    }

    fun removeDraftPhoto(url: String) {
        if (StagedPhotos.isStaged(url)) {
            viewModelScope.launch { housePhotoRepository.discardStaged(url) }
        }
        localState.update { current ->
            current.copy(draftPhotos = current.draftPhotos.filter { it != url })
        }
    }

    fun addDraftPhoto(
        bytes: ByteArray,
        filename: String,
        contentType: String,
        onResult: (Result<String>) -> Unit = {},
    ) {
        if (localState.value.isUploading) {
            onResult(Result.failure(IllegalStateException("Upload already in progress")))
            return
        }
        localState.update { it.copy(isUploading = true) }
        viewModelScope.launch {
            val result = housePhotoRepository.stagePhoto(bytes)
            result.onSuccess { url ->
                localState.update { current ->
                    current.copy(
                        isUploading = false,
                        draftPhotos = if (url in current.draftPhotos) {
                            current.draftPhotos
                        } else {
                            current.draftPhotos + url
                        },
                    )
                }
            }.onFailure { error ->
                localState.update {
                    it.copy(isUploading = false, message = error.message ?: "Upload failed")
                }
            }
            onResult(result)
        }
    }

    fun showMessage(message: String) {
        localState.update { it.copy(message = message) }
    }

    fun saveDraftPhotos() {
        val customerId = localState.value.editingCustomerId ?: return
        if (localState.value.isSavingEditor || localState.value.isUploading) return
        val draft = localState.value.draftPhotos
        localState.update { it.copy(isSavingEditor = true) }
        viewModelScope.launch {
            val remoteOnly = draft.filterNot { StagedPhotos.isStaged(it) }
            var result = housePhotoRepository.setHousePictures(customerId, remoteOnly)
            if (result.isSuccess) {
                for (entry in draft.filter { StagedPhotos.isStaged(it) }) {
                    val enqueueResult = housePhotoRepository.enqueuePhotoUpload(customerId, entry)
                    if (enqueueResult.isFailure) {
                        result = enqueueResult
                        break
                    }
                }
            }
            result.onSuccess {
                localState.update {
                    it.copy(
                        isSavingEditor = false,
                        editingCustomerId = null,
                        draftPhotos = emptyList(),
                        message = "Changes saved",
                    )
                }
            }.onFailure { error ->
                localState.update {
                    it.copy(
                        isSavingEditor = false,
                        message = error.message ?: "Failed to save",
                    )
                }
            }
        }
    }

    fun dismissMessage() {
        localState.update { it.copy(message = null) }
    }
}
