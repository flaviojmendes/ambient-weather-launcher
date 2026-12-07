package com.ambient.weatherlauncher.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ambient.weatherlauncher.BuildConfig
import com.ambient.weatherlauncher.data.model.GitHubReleaseAssetDto
import com.ambient.weatherlauncher.data.model.GitHubReleaseDto
import com.ambient.weatherlauncher.data.model.OtaReleaseInfo
import com.ambient.weatherlauncher.data.model.OtaUpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class OtaInstallLaunchResult {
    LAUNCHED,
    PERMISSION_REQUIRED,
    FAILED
}

internal const val OTA_GITHUB_REPO_OWNER = "flaviojmendes"
internal const val OTA_GITHUB_REPO_NAME = "ambient-weather-launcher"
internal const val OTA_GITHUB_REPO_SLUG = "$OTA_GITHUB_REPO_OWNER/$OTA_GITHUB_REPO_NAME"
internal const val OTA_GITHUB_LATEST_RELEASE_URL =
    "https://api.github.com/repos/$OTA_GITHUB_REPO_SLUG/releases/latest"

/**
 * Normalizes tags such as "v1.2.3" or " V1.2.3-beta.1 " to "1.2.3" / "1.2.3-beta.1".
 */
fun normalizeVersionTag(raw: String): String =
    raw.trim().removePrefix("v").removePrefix("V").trim()

/**
 * Extracts numeric version segments (e.g. "v1.2.10-rc1" -> [1, 2, 10]) for reliable semver ordering.
 */
internal fun parseVersionNumbers(raw: String): List<Int> {
    val clean = normalizeVersionTag(raw).substringBefore('-').substringBefore('+')
    if (clean.isBlank()) return emptyList()
    return clean.split('.').mapNotNull { part ->
        part.takeWhile { it.isDigit() }.toIntOrNull()
    }
}

/**
 * Returns true strictly when [remoteTag] represents a newer release version than [currentVersion].
 */
fun isRemoteVersionNewer(currentVersion: String, remoteTag: String): Boolean {
    val currentParts = parseVersionNumbers(currentVersion)
    val remoteParts = parseVersionNumbers(remoteTag)
    if (remoteParts.isEmpty()) return false
    if (currentParts.isEmpty()) return true

    val maxLen = maxOf(currentParts.size, remoteParts.size)
    for (i in 0 until maxLen) {
        val cur = currentParts.getOrElse(i) { 0 }
        val rem = remoteParts.getOrElse(i) { 0 }
        if (rem != cur) return rem > cur
    }
    val curHasPre = normalizeVersionTag(currentVersion).contains('-')
    val remHasPre = normalizeVersionTag(remoteTag).contains('-')
    return curHasPre && !remHasPre
}

/**
 * Selects the best installable APK asset from a GitHub Release, preferring release-signed APKs.
 */
fun selectBestReleaseApkAsset(assets: List<GitHubReleaseAssetDto>): GitHubReleaseAssetDto? {
    val apks = assets.filter { asset ->
        asset.browserDownloadUrl.isNotBlank() &&
            asset.name.lowercase(Locale.ROOT).endsWith(".apk")
    }
    if (apks.isEmpty()) return null
    return apks.firstOrNull { asset ->
        val lower = asset.name.lowercase(Locale.ROOT)
        lower.contains("release") && !lower.contains("unsigned")
    } ?: apks.firstOrNull { asset ->
        val lower = asset.name.lowercase(Locale.ROOT)
        !lower.contains("debug") && !lower.contains("unsigned")
    } ?: apks.first()
}

/**
 * Converts a [GitHubReleaseDto] into [OtaReleaseInfo] only if it is a published release with an APK
 * newer than [currentVersion].
 */
fun parseGitHubReleaseForOta(
    release: GitHubReleaseDto,
    currentVersion: String
): OtaReleaseInfo? {
    if (release.draft || release.prerelease) return null
    if (!isRemoteVersionNewer(currentVersion, release.tagName)) return null
    val apk = selectBestReleaseApkAsset(release.assets) ?: return null
    val cleanVersion = normalizeVersionTag(release.tagName)
    return OtaReleaseInfo(
        tagName = release.tagName.trim(),
        versionName = cleanVersion,
        releaseTitle = release.name.trim().ifBlank { "v$cleanVersion" },
        releaseNotes = release.body.trim(),
        htmlUrl = release.htmlUrl.trim().ifBlank {
            "https://github.com/$OTA_GITHUB_REPO_SLUG/releases/latest"
        },
        apkFileName = apk.name.trim(),
        apkDownloadUrl = apk.browserDownloadUrl.trim(),
        apkSizeBytes = apk.size.coerceAtLeast(0L)
    )
}

object OtaUpdateManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow<OtaUpdateState>(OtaUpdateState.Idle)
    val state: StateFlow<OtaUpdateState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun checkForUpdates(currentVersion: String = BuildConfig.VERSION_NAME) {
        if (_state.value is OtaUpdateState.Checking || _state.value is OtaUpdateState.Downloading) {
            return
        }
        activeJob?.cancel()
        activeJob = scope.launch {
            _state.value = OtaUpdateState.Checking
            _state.value = fetchLatestReleaseState(currentVersion)
        }
    }

    fun downloadAndPromptInstall(context: Context, release: OtaReleaseInfo) {
        if (_state.value is OtaUpdateState.Downloading) return
        val appContext = context.applicationContext
        activeJob?.cancel()
        activeJob = scope.launch {
            _state.value = OtaUpdateState.Downloading(
                release = release,
                progressFraction = 0f,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = downloadReleaseApk(appContext, release) { downloaded, total ->
                val effectiveTotal = if (total > 0L) total else release.apkSizeBytes
                val fraction = if (effectiveTotal > 0L) {
                    (downloaded.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                _state.value = OtaUpdateState.Downloading(
                    release = release,
                    progressFraction = fraction,
                    downloadedBytes = downloaded,
                    totalBytes = effectiveTotal
                )
            }
            result.fold(
                onSuccess = { apkFile ->
                    val launchResult = withContext(Dispatchers.Main) {
                        launchApkInstaller(appContext, apkFile)
                    }
                    _state.value = when (launchResult) {
                        OtaInstallLaunchResult.LAUNCHED -> OtaUpdateState.ReadyToInstall(
                            release = release,
                            apkPath = apkFile.absolutePath,
                            waitingForInstallPermission = false
                        )
                        OtaInstallLaunchResult.PERMISSION_REQUIRED -> OtaUpdateState.ReadyToInstall(
                            release = release,
                            apkPath = apkFile.absolutePath,
                            waitingForInstallPermission = true
                        )
                        OtaInstallLaunchResult.FAILED -> OtaUpdateState.Error(
                            "Could not open Android package installer."
                        )
                    }
                },
                onFailure = { err ->
                    _state.value = OtaUpdateState.Error(
                        err.message?.takeIf { it.isNotBlank() } ?: "Download failed."
                    )
                }
            )
        }
    }

    fun installDownloadedApk(context: Context, release: OtaReleaseInfo, apkPath: String) {
        val apkFile = File(apkPath)
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            _state.value = OtaUpdateState.UpdateAvailable(release)
            return
        }
        val launchResult = launchApkInstaller(context.applicationContext, apkFile)
        _state.value = when (launchResult) {
            OtaInstallLaunchResult.LAUNCHED -> OtaUpdateState.ReadyToInstall(
                release = release,
                apkPath = apkPath,
                waitingForInstallPermission = false
            )
            OtaInstallLaunchResult.PERMISSION_REQUIRED -> OtaUpdateState.ReadyToInstall(
                release = release,
                apkPath = apkPath,
                waitingForInstallPermission = true
            )
            OtaInstallLaunchResult.FAILED -> OtaUpdateState.Error(
                "Could not open Android package installer."
            )
        }
    }

    private fun fetchLatestReleaseState(currentVersion: String): OtaUpdateState {
        return runCatching {
            val request = Request.Builder()
                .url(OTA_GITHUB_LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AmbientWeatherLauncher/$currentVersion")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return OtaUpdateState.UpToDate(currentVersion)
                }
                if (!response.isSuccessful) {
                    return OtaUpdateState.Error("GitHub API returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return OtaUpdateState.Error("Empty response from GitHub Releases.")
                }
                val dto = json.decodeFromString<GitHubReleaseDto>(body)
                val available = parseGitHubReleaseForOta(dto, currentVersion)
                if (available != null) {
                    OtaUpdateState.UpdateAvailable(available)
                } else {
                    OtaUpdateState.UpToDate(currentVersion)
                }
            }
        }.getOrElse { err ->
            OtaUpdateState.Error(
                err.message?.takeIf { it.isNotBlank() } ?: "Network error while checking for updates."
            )
        }
    }

    private fun downloadReleaseApk(
        context: Context,
        release: OtaReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = runCatching {
        val otaDir = File(context.cacheDir, "ota").apply { mkdirs() }
        // Prune older cached APKs before downloading the new one
        otaDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }
        val safeName = release.apkFileName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "ambient-weather-launcher-${release.versionName}.apk" }
        val partFile = File(otaDir, "$safeName.part")
        val finalFile = File(otaDir, safeName)

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("User-Agent", "AmbientWeatherLauncher/${BuildConfig.VERSION_NAME}")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} downloading update APK.")
            }
            val body = response.body ?: error("Empty APK download stream.")
            val totalBytes = body.contentLength()
            var downloaded = 0L
            var lastReported = 0L
            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= 65_536L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastReported = downloaded
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }
            if (downloaded < 4L) {
                partFile.delete()
                error("Downloaded APK file is empty.")
            }
            // Verify standard APK (ZIP) magic bytes: PK\x03\x04
            val header = ByteArray(4)
            partFile.inputStream().use { it.read(header) }
            val isZip = header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
            if (!isZip) {
                partFile.delete()
                error("Downloaded file is not a valid Android APK.")
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            finalFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): OtaInstallLaunchResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return if (runCatching { context.startActivity(permIntent) }.isSuccess) {
                OtaInstallLaunchResult.PERMISSION_REQUIRED
            } else {
                OtaInstallLaunchResult.FAILED
            }
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            OtaInstallLaunchResult.LAUNCHED
        }.getOrElse {
            OtaInstallLaunchResult.FAILED
        }
    }
}
