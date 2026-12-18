package com.anfaro.courier.core.data.util

import android.content.Context
import java.io.File
import java.util.UUID

/**
 * Cache-first staging for house photos: compressed JPEGs waiting to be
 * uploaded by the sync engine (`photo.upload` outbox items).
 *
 * Draft photo lists mix remote URLs (`https://…`) with staged entries
 * (`local:<fileName>`). Staged files live in internal storage (not the
 * evictable cache) under `files/photos/pending/`.
 */
object StagedPhotos {
    const val LOCAL_PREFIX = "local:"

    fun pendingDir(context: Context): File =
        File(context.filesDir, "photos/pending").apply { mkdirs() }

    fun isStaged(entry: String): Boolean = entry.startsWith(LOCAL_PREFIX)

    fun stagedFileName(entry: String): String? =
        if (isStaged(entry)) entry.removePrefix(LOCAL_PREFIX) else null

    fun fileFor(context: Context, fileName: String): File =
        File(pendingDir(context), fileName)

    fun fileForEntry(context: Context, entry: String): File? =
        stagedFileName(entry)?.let { fileFor(context, it) }

    /** Writes compressed bytes to a new staged file; returns its file name. */
    fun stage(context: Context, bytes: ByteArray): String {
        val fileName = "pending_${UUID.randomUUID()}.jpg"
        fileFor(context, fileName).writeBytes(bytes)
        return fileName
    }

    fun delete(context: Context, fileName: String) {
        runCatching { fileFor(context, fileName).delete() }
    }

    fun deleteEntry(context: Context, entry: String) {
        stagedFileName(entry)?.let { delete(context, it) }
    }

    fun listStagedFileNames(context: Context): List<String> =
        pendingDir(context).listFiles()?.map { it.name }.orEmpty()
}
