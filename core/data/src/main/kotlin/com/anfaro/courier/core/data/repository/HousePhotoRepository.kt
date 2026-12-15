package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.housePhotoUrls
import com.anfaro.courier.core.data.sync.housePhotoUrlsJson
import com.anfaro.courier.core.data.sync.sanitizePhotoUrls
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.network.MediaApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HousePhotoRepository @Inject constructor(
    private val customerDao: CustomerDao,
    private val clusterDao: ClusterDao,
    private val customerRepository: CustomerRepository,
    private val mediaApi: MediaApi,
    private val sessionStore: SessionStore,
) {
    /** Raw stored photo URLs for a customer (primary-URL fallback applied). */
    fun photoUrls(customer: CustomerEntity): List<String> = housePhotoUrls(customer)

    /** Displayable photo URLs: http(s) only, trimmed, de-duplicated. */
    fun displayPhotoUrls(customer: CustomerEntity): List<String> =
        sanitizePhotoUrls(housePhotoUrls(customer))

    /**
     * Uploads one compressed photo to the backend `/api/upload` endpoint and
     * returns its hosted URL. Requires network + an active session; callers
     * should only persist the returned URL after this succeeds.
     */
    suspend fun uploadPhoto(
        bytes: ByteArray,
        filename: String,
        contentType: String,
    ): Result<String> {
        val session = sessionStore.session.value
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Photo is empty"))
        }
        return try {
            val url = mediaApi.uploadHousePhoto(
                token = session.token,
                bytes = bytes,
                filename = filename,
                contentType = contentType,
                baseUrl = session.baseUrl,
            )
            Result.success(url)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Replaces a customer's house photos (sanitized) through the normal
     * offline outbox path: local Room update + coalesced `customer.upsert`.
     */
    suspend fun setHousePictures(customerId: String, urls: List<String>): Result<Unit> {
        val existing = customerDao.getById(customerId)
            ?: return Result.failure(IllegalStateException("Customer not found"))
        return persistPhotos(existing, sanitizePhotoUrls(urls))
    }

    /**
     * Removes one photo URL offline-first: the local list is updated and a
     * `customer.upsert` with the remaining photos is queued for sync. Other
     * stored URLs are preserved as-is.
     */
    suspend fun removeHousePicture(customerId: String, url: String): Result<Unit> {
        val existing = customerDao.getById(customerId)
            ?: return Result.failure(IllegalStateException("Customer not found"))
        val remaining = housePhotoUrls(existing).filter { it != url }
        return persistPhotos(existing, remaining)
    }

    private suspend fun persistPhotos(existing: CustomerEntity, photos: List<String>): Result<Unit> {
        val updated = existing.copy(
            housePictureUrl = photos.firstOrNull(),
            housePicturesJson = housePhotoUrlsJson(photos),
        )
        val clusterIds = clusterDao.clusterIdsForCustomer(existing.id)
        return customerRepository.save(updated, clusterIds).map { Unit }
    }
}
