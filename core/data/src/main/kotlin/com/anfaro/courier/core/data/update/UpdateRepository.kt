package com.anfaro.courier.core.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.anfaro.courier.core.network.UpdateApi
import com.anfaro.courier.core.network.model.GitHubReleaseDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Public repository whose GitHub Releases the updater polls. */
const val UPDATE_REPO_OWNER = "anfaro"
const val UPDATE_REPO_NAME = "courier-app-android"

data class AvailableUpdate(
    val version: String,
    val tag: String,
    val notes: String?,
    val apkAssetName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val sha256: String?,
)

/**
 * Compares dotted version strings ("0.1.0-alpha.1" style): numeric core
 * first (missing components = 0), then prerelease rules (a bare release
 * outranks any prerelease of the same core version; prerelease tokens
 * compare numerically when both numeric, numeric < alphanumeric).
 * A trailing "-debug" (debug variant suffix) is ignored.
 */
fun compareVersions(a: String, b: String): Int {
    fun parse(v: String): Pair<List<Int>, List<String>?> {
        val clean = v.trim().removePrefix("v").removeSuffix("-debug")
        val corePart = clean.substringBefore("-")
        val prePart = clean.substringAfter("-", "").ifEmpty { null }
        val core = corePart.split(".").map { it.toIntOrNull() ?: 0 }
        return core to prePart?.split(".")
    }
    val (coreA, preA) = parse(a)
    val (coreB, preB) = parse(b)
    val len = maxOf(coreA.size, coreB.size)
    for (i in 0 until len) {
        val cmp = (coreA.getOrElse(i) { 0 }).compareTo(coreB.getOrElse(i) { 0 })
        if (cmp != 0) return cmp
    }
    if (preA == null && preB == null) return 0
    if (preA == null) return 1
    if (preB == null) return -1
    val preLen = maxOf(preA.size, preB.size)
    for (i in 0 until preLen) {
        val ta = preA.getOrNull(i) ?: return -1
        val tb = preB.getOrNull(i) ?: return 1
        val na = ta.toIntOrNull()
        val nb = tb.toIntOrNull()
        val cmp = when {
            na != null && nb != null -> na.compareTo(nb)
            na != null -> -1
            nb != null -> 1
            else -> ta.compareTo(tb)
        }
        if (cmp != 0) return cmp
    }
    return 0
}

/** Parses SHA256SUMS.txt lines ("<hash>  <filename>") into name -> hash. */
fun parseSha256Sums(text: String): Map<String, String> =
    text.lineSequence()
        .map { it.trim() }
        .filter { it.length > 65 }
        .mapNotNull { line ->
            val hash = line.substring(0, 64)
            val name = line.substring(64).trim().trimStart('*')
            if (name.isEmpty() || !hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                null
            } else {
                name to hash.lowercase()
            }
        }
        .toMap()

/**
 * Pure selection logic: highest non-draft release strictly newer than
 * [currentVersion] that ships an .apk asset (and its checksum when the
 * release includes SHA256SUMS.txt).
 */
fun pickAvailableUpdate(
    releases: List<GitHubReleaseDto>,
    currentVersion: String,
    shaSumsByTag: Map<String, Map<String, String>> = emptyMap(),
): AvailableUpdate? {
    val candidates = releases.filter { !it.draft }
    val newest = candidates.maxWithOrNull { x, y -> compareVersions(x.tagName, y.tagName) }
        ?: return null
    if (compareVersions(newest.tagName, currentVersion) <= 0) return null
    val apk = newest.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        ?: return null
    return AvailableUpdate(
        version = newest.tagName.removePrefix("v"),
        tag = newest.tagName,
        notes = newest.body?.trim()?.ifEmpty { null },
        apkAssetName = apk.name,
        apkUrl = apk.browserDownloadUrl,
        apkSizeBytes = apk.size,
        sha256 = shaSumsByTag[newest.tagName]?.get(apk.name),
    )
}

@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updateApi: UpdateApi,
) {
    private val prefs = context.getSharedPreferences("courier_update", Context.MODE_PRIVATE)

    val currentVersion: String
        get() = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }.getOrDefault("")

    /** Debug builds (".debug" applicationId suffix) install via CI artifacts, not releases. */
    val isDebugBuild: Boolean
        get() = context.packageName.endsWith(".debug")

    fun canAutoCheck(): Boolean {
        if (isDebugBuild) return false
        val last = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        return System.currentTimeMillis() - last > AUTO_CHECK_INTERVAL_MS
    }

    fun dismissedTag(): String? = prefs.getString(KEY_DISMISSED_TAG, null)

    suspend fun checkForUpdate(force: Boolean = false): Result<AvailableUpdate?> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (isDebugBuild) return@runCatching null
                val releases = updateApi.listReleases(UPDATE_REPO_OWNER, UPDATE_REPO_NAME)
                val sums = mutableMapOf<String, Map<String, String>>()
                // Fetch checksums only for the likely candidate (newest release).
                val newest = releases.filter { !it.draft }
                    .maxWithOrNull { x, y -> compareVersions(x.tagName, y.tagName) }
                if (newest != null) {
                    val sumsAsset = newest.assets.firstOrNull { it.name == "SHA256SUMS.txt" }
                    if (sumsAsset != null) {
                        runCatching {
                            sums[newest.tagName] =
                                parseSha256Sums(updateApi.downloadText(sumsAsset.browserDownloadUrl))
                        }
                    }
                }
                prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()
                pickAvailableUpdate(releases, currentVersion, sums)
            }
        }

    fun dismiss(tag: String) {
        prefs.edit().putString(KEY_DISMISSED_TAG, tag).apply()
    }

    private fun updatesDir(): File = File(context.cacheDir, "updates")

    fun cachedUpdateFile(update: AvailableUpdate): File = File(updatesDir(), update.apkAssetName)

    /** Total bytes of downloaded update APKs currently cached. */
    fun cachedSizeBytes(): Long =
        updatesDir().listFiles()?.filter { it.name.endsWith(".apk") }?.sumOf { it.length() } ?: 0L

    /** Deletes every cached update APK; returns how many files were removed. */
    fun deleteCachedUpdates(): Int {
        var removed = 0
        updatesDir().listFiles()?.forEach { file ->
            if (file.name.endsWith(".apk") && file.delete()) removed++
        }
        return removed
    }

    /**
     * Deletes cached APKs whose version is no longer newer than the
     * installed one (i.e. the update was installed since downloading).
     * Asset names look like courier-<version>-release.apk.
     */
    fun pruneInstalledUpdates() {
        val current = currentVersion
        if (current.isBlank()) return
        updatesDir().listFiles()?.forEach { file ->
            val version = file.name
                .removePrefix("courier-")
                .removeSuffix("-release.apk")
            if (version != file.name && compareVersions(current, version) >= 0) {
                file.delete()
            }
        }
    }

    suspend fun download(
        update: AvailableUpdate,
        onProgress: (Float?) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dest = cachedUpdateFile(update)
            if (dest.exists() && dest.length() > 0L) {
                // Reuse a previously verified download (e.g. after the user
                // returns from the unknown-sources permission screen).
                val expected = update.sha256
                val valid = if (expected != null) {
                    sha256Hex(dest).equals(expected, ignoreCase = true)
                } else {
                    update.apkSizeBytes <= 0L || dest.length() == update.apkSizeBytes
                }
                if (valid) {
                    onProgress(1f)
                    return@runCatching dest
                }
                dest.delete()
            }
            updateApi.downloadToFile(update.apkUrl, dest, onProgress)
            val expected = update.sha256
            if (expected != null) {
                val actual = sha256Hex(dest)
                if (!actual.equals(expected, ignoreCase = true)) {
                    dest.delete()
                    throw IllegalStateException("Downloaded APK checksum mismatch")
                }
            }
            // Prune superseded cached APKs from older versions.
            updatesDir().listFiles()?.forEach { file ->
                if (file.name.endsWith(".apk") && file.name != dest.name) file.delete()
            }
            dest
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /** Opens the system installer for [apk]; returns false when the install permission is missing. */
    fun install(apk: File): Boolean {
        if (!canInstallPackages()) {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        return true
    }

    companion object {
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private const val KEY_DISMISSED_TAG = "dismissed_tag"
        private const val AUTO_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    }
}
