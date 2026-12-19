package com.anfaro.courier.core.data.repository

import android.content.Context
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.data.util.StagedPhotos
import com.anfaro.courier.core.data.sync.housePhotoUrls
import com.anfaro.courier.core.data.sync.housePhotoUrlsJson
import com.anfaro.courier.core.data.sync.sanitizePhotoUrls
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.network.MediaApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HousePhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val customerDao: CustomerDao,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter,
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


    // --- Cache-first staging (deferred background upload) ---

    /** Writes compressed bytes to staged storage; returns the draft entry (`local:<fileName>`). */
    suspend fun stagePhoto(bytes: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = StagedPhotos.stage(context, bytes)
            StagedPhotos.LOCAL_PREFIX + fileName
        }
    }

    fun stagedFileExists(fileName: String): Boolean =
        StagedPhotos.fileFor(context, fileName).exists()

    fun stagedFile(fileName: String): java.io.File = StagedPhotos.fileFor(context, fileName)

    /** Deletes a staged file (best-effort). */
    fun deleteStagedFile(fileName: String) = StagedPhotos.delete(context, fileName)

    /** Discards a staged draft entry: deletes its file and any queued upload. */
    suspend fun discardStaged(entry: String) {
        val fileName = StagedPhotos.stagedFileName(entry) ?: return
        StagedPhotos.delete(context, fileName)
        outboxDao.deletePendingForEntity(fileName)
    }

    /** Queues a background upload for a staged photo (processed by SyncEngine). */
    suspend fun enqueuePhotoUpload(customerId: String, entry: String): Result<Unit> {
        val fileName = StagedPhotos.stagedFileName(entry)
            ?: return Result.success(Unit)
        return try {
            outboxWriter.enqueue(
                type = PHOTO_UPLOAD_TYPE,
                entityId = fileName,
                payload = buildJsonObject {
                    put("customerId", customerId)
                    put("fileName", fileName)
                },
                baseVersion = null,
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Staged draft entries still queued for upload for this customer, in queue order. */
    suspend fun pendingStagedPhotos(customerId: String): List<String> {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        return outboxDao.pending()
            .filter { it.type == PHOTO_UPLOAD_TYPE }
            .mapNotNull { item ->
                val payload = runCatching {
                    json.parseToJsonElement(item.payloadJson).jsonObject
                }.getOrNull() ?: return@mapNotNull null
                val owner = payload["customerId"]?.let {
                    runCatching { it.jsonPrimitive.content }.getOrNull()
                }
                val fileName = payload["fileName"]?.let {
                    runCatching { it.jsonPrimitive.content }.getOrNull()
                } ?: item.entityId
                if (owner == customerId && stagedFileExists(fileName)) {
                    StagedPhotos.LOCAL_PREFIX + fileName
                } else {
                    null
                }
            }
    }

    /** Deletes staged files not referenced by [keepEntries] (orphan sweep). */
    suspend fun cleanupOrphanedStaged(keepEntries: Collection<String>) {
        val keep = keepEntries.mapNotNull { StagedPhotos.stagedFileName(it) }.toSet()
        val queued = outboxDao.pending()
            .filter { it.type == PHOTO_UPLOAD_TYPE }
            .map { it.entityId }
            .toSet()
        withContext(Dispatchers.IO) {
            StagedPhotos.listStagedFileNames(context)
                .filter { it !in keep && it !in queued }
                .forEach { StagedPhotos.delete(context, it) }
        }
    }

    /** Appends an uploaded photo URL to the customer (offline-first persist). */
    suspend fun appendUploadedPhoto(customerId: String, url: String): Result<Unit> {
        val existing = customerDao.getById(customerId)
            ?: return Result.failure(IllegalStateException("Customer not found"))
        val photos = (housePhotoUrls(existing).filter {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        } + url).distinct()
        return persistPhotos(existing, photos)
    }

    /** Uploads one staged file with an explicit (refreshed) token. */
    suspend fun uploadStagedFile(
        fileName: String,
        token: String,
        baseUrl: String?,
    ): Result<String> {
        val bytes = withContext(Dispatchers.IO) {
            StagedPhotos.fileFor(context, fileName).readBytes()
        }
        return try {
            Result.success(mediaApi.uploadHousePhoto(token, bytes, fileName, "image/jpeg", baseUrl))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val PHOTO_UPLOAD_TYPE = "photo.upload"
    }

    private suspend fun persistPhotos(existing: CustomerEntity, photos: List<String>): Result<Unit> {
        val updated = existing.copy(
            housePictureUrl = photos.firstOrNull(),
            housePicturesJson = housePhotoUrlsJson(photos),
        )
        val clusterIds = clusterDao.clusterIdsForCustomer(existing.id)
        // Direct Room write + outbox enqueue (not CustomerRepository.save):
        // a photo append must not be blocked by unrelated full-customer
        // validation (e.g. a legacy blank address in Room). The server
        // still validates the resulting customer.upsert payload.
        return try {
            customerDao.upsert(updated)
            outboxWriter.enqueueUpsert(
                type = "customer.upsert",
                entityId = updated.id,
                payload = com.anfaro.courier.core.data.sync.MutationPayloads.customer(updated, clusterIds),
                baseVersion = existing.serverVersion.takeIf { it > 0 },
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
