package com.ambient.weatherlauncher.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url")
    val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type")
    val contentType: String = ""
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url")
    val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

data class OtaReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkFileName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

sealed interface OtaUpdateState {
    data object Idle : OtaUpdateState
    data object Checking : OtaUpdateState
    data class UpToDate(val currentVersion: String) : OtaUpdateState
    data class UpdateAvailable(val release: OtaReleaseInfo) : OtaUpdateState
    data class Downloading(
        val release: OtaReleaseInfo,
        val progressFraction: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : OtaUpdateState
    data class ReadyToInstall(
        val release: OtaReleaseInfo,
        val apkPath: String,
        val waitingForInstallPermission: Boolean = false
    ) : OtaUpdateState
    data class Error(val message: String) : OtaUpdateState
}
