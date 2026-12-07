package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.GitHubReleaseAssetDto
import com.ambient.weatherlauncher.data.model.GitHubReleaseDto
import com.ambient.weatherlauncher.data.update.isRemoteVersionNewer
import com.ambient.weatherlauncher.data.update.normalizeVersionTag
import com.ambient.weatherlauncher.data.update.parseGitHubReleaseForOta
import com.ambient.weatherlauncher.data.update.selectBestReleaseApkAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtaUpdateManagerTest {

    @Test
    fun normalizeVersionTag_stripsLeadingVAndWhitespace() {
        assertEquals("1.2.3", normalizeVersionTag("v1.2.3"))
        assertEquals("1.2.3", normalizeVersionTag("  V1.2.3  "))
        assertEquals("2.0.0-beta.1", normalizeVersionTag("v2.0.0-beta.1"))
    }

    @Test
    fun isRemoteVersionNewer_comparesSemverSegmentsNumerically() {
        assertTrue(isRemoteVersionNewer("1.0.0", "v1.0.1"))
        assertTrue(isRemoteVersionNewer("1.0.0", "v1.1.0"))
        assertTrue(isRemoteVersionNewer("1.2.0", "v1.10.0"))
        assertTrue(isRemoteVersionNewer("1.9.9", "v2.0.0"))
        assertTrue(isRemoteVersionNewer("1.0.0-beta.1", "v1.0.0"))

        assertFalse(isRemoteVersionNewer("1.0.0", "v1.0.0"))
        assertFalse(isRemoteVersionNewer("1.0.2", "v1.0.1"))
        assertFalse(isRemoteVersionNewer("2.0.0", "v1.9.9"))
        assertFalse(isRemoteVersionNewer("1.0.0", "v1.0.0-rc1"))
        assertFalse(isRemoteVersionNewer("1.0.0", ""))
    }

    @Test
    fun selectBestReleaseApkAsset_prefersSignedReleaseApk() {
        val assets = listOf(
            GitHubReleaseAssetDto(
                name = "ambient-weather-launcher-v1.0.1-release.apk.sha256",
                browserDownloadUrl = "https://example.com/sha256"
            ),
            GitHubReleaseAssetDto(
                name = "app-debug.apk",
                browserDownloadUrl = "https://example.com/debug.apk"
            ),
            GitHubReleaseAssetDto(
                name = "app-release-unsigned.apk",
                browserDownloadUrl = "https://example.com/unsigned.apk"
            ),
            GitHubReleaseAssetDto(
                name = "ambient-weather-launcher-v1.0.1-release.apk",
                browserDownloadUrl = "https://example.com/release.apk",
                size = 18_500_000L
            )
        )
        val best = selectBestReleaseApkAsset(assets)
        assertNotNull(best)
        assertEquals("ambient-weather-launcher-v1.0.1-release.apk", best?.name)
    }

    @Test
    fun parseGitHubReleaseForOta_ignoresDraftPrereleaseAndOlderVersions() {
        val apkAsset = GitHubReleaseAssetDto(
            name = "ambient-weather-launcher-v1.1.0-release.apk",
            browserDownloadUrl = "https://github.com/flaviojmendes/ambient-weather-launcher/releases/download/v1.1.0/ambient-weather-launcher-v1.1.0-release.apk",
            size = 19_200_000L
        )
        val validRelease = GitHubReleaseDto(
            tagName = "v1.1.0",
            name = "Ambient Weather Launcher v1.1.0",
            body = "Battery and parallax improvements",
            htmlUrl = "https://github.com/flaviojmendes/ambient-weather-launcher/releases/tag/v1.1.0",
            draft = false,
            prerelease = false,
            assets = listOf(apkAsset)
        )

        val parsed = parseGitHubReleaseForOta(validRelease, currentVersion = "1.0.0")
        assertNotNull(parsed)
        assertEquals("1.1.0", parsed?.versionName)
        assertEquals(apkAsset.browserDownloadUrl, parsed?.apkDownloadUrl)

        assertNull(parseGitHubReleaseForOta(validRelease, currentVersion = "1.1.0"))
        assertNull(parseGitHubReleaseForOta(validRelease.copy(draft = true), currentVersion = "1.0.0"))
        assertNull(parseGitHubReleaseForOta(validRelease.copy(prerelease = true), currentVersion = "1.0.0"))
        assertNull(parseGitHubReleaseForOta(validRelease.copy(assets = emptyList()), currentVersion = "1.0.0"))
    }
}
