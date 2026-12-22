package com.anfaro.courier.core.data.update

import com.anfaro.courier.core.network.model.GitHubAssetDto
import com.anfaro.courier.core.network.model.GitHubReleaseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRepositoryTest {

    @Test
    fun `compareVersions orders numeric cores`() {
        assertTrue(compareVersions("0.2.0", "0.1.9") > 0)
        assertTrue(compareVersions("v1.0.0", "0.9.9") > 0)
        assertEquals(0, compareVersions("1.0", "1.0.0"))
        assertTrue(compareVersions("2.0.0", "10.0.0") < 0)
    }

    @Test
    fun `compareVersions ranks release above prerelease`() {
        assertTrue(compareVersions("0.1.0", "0.1.0-alpha.1") > 0)
        assertTrue(compareVersions("0.1.0-alpha.2", "0.1.0-alpha.1") > 0)
        assertTrue(compareVersions("0.1.0-alpha.1", "0.1.0-beta.1") < 0)
        assertEquals(0, compareVersions("0.1.0-alpha.1-debug", "0.1.0-alpha.1"))
    }

    @Test
    fun `parseSha256Sums extracts hash and filename`() {
        val text = """
            abcdef0123456789abcdef0123456789abcdef0123456789abcdef01234567ab  courier-0.2.0-release.apk
            0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef *courier-0.2.0-release.aab
            garbage line
        """.trimIndent()
        val sums = parseSha256Sums(text)
        assertEquals(2, sums.size)
        assertEquals(
            "abcdef0123456789abcdef0123456789abcdef0123456789abcdef01234567ab",
            sums["courier-0.2.0-release.apk"],
        )
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            sums["courier-0.2.0-release.aab"],
        )
    }

    private fun release(tag: String, draft: Boolean = false, vararg assetNames: String) =
        GitHubReleaseDto(
            tagName = tag,
            draft = draft,
            assets = assetNames.map { GitHubAssetDto(name = it, browserDownloadUrl = "https://x/$it", size = 42) },
        )

    @Test
    fun `pickAvailableUpdate selects newest newer release with apk`() {
        val releases = listOf(
            release("v0.1.0-alpha.1", assetNames = arrayOf("courier-0.1.0-alpha.1-release.apk")),
            release("v0.2.0", assetNames = arrayOf("courier-0.2.0-release.apk", "SHA256SUMS.txt")),
            release("v9.9.9", draft = true, assetNames = arrayOf("courier-9.9.9-release.apk")),
        )
        val sums = mapOf("v0.2.0" to mapOf("courier-0.2.0-release.apk" to "deadbeef"))
        val picked = pickAvailableUpdate(releases, "0.1.0-alpha.1", sums)
        assertEquals("0.2.0", picked?.version)
        assertEquals("courier-0.2.0-release.apk", picked?.apkAssetName)
        assertEquals("deadbeef", picked?.sha256)
    }

    @Test
    fun `pickAvailableUpdate returns null when up to date or no apk`() {
        val releases = listOf(release("v0.1.0", assetNames = arrayOf("courier-0.1.0-release.apk")))
        assertNull(pickAvailableUpdate(releases, "0.1.0"))
        assertNull(pickAvailableUpdate(releases, "0.2.0"))
        val noApk = listOf(release("v0.2.0", assetNames = arrayOf("SHA256SUMS.txt")))
        assertNull(pickAvailableUpdate(noApk, "0.1.0"))
    }
}
