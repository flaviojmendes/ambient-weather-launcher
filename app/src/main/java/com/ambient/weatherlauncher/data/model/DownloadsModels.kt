package com.ambient.weatherlauncher.data.model

import java.util.Locale

enum class DownloadFileKind {
    IMAGE,
    PDF,
    VIDEO,
    AUDIO,
    ARCHIVE,
    APK,
    DOCUMENT,
    OTHER
}

data class RecentDownloadItem(
    val id: String,
    val displayName: String,
    val filePath: String,
    val contentUriString: String = "",
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val kind: DownloadFileKind
)

data class RecentDownloadsUiState(
    val hasAccess: Boolean = false,
    val items: List<RecentDownloadItem> = emptyList(),
    val isLoading: Boolean = false
)

fun isVisibleDownloadFile(name: String, isDirectory: Boolean): Boolean {
    if (isDirectory) return false
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed.startsWith(".")) return false
    val lower = trimmed.lowercase(Locale.ROOT)
    return !lower.endsWith(".crdownload") &&
        !lower.endsWith(".part") &&
        !lower.endsWith(".tmp")
}

fun classifyDownloadKind(fileName: String, mimeType: String): DownloadFileKind {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val mime = mimeType.lowercase(Locale.ROOT)
    return when {
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp", "svg") ->
            DownloadFileKind.IMAGE
        mime == "application/pdf" || ext == "pdf" ->
            DownloadFileKind.PDF
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "webm", "avi") ->
            DownloadFileKind.VIDEO
        mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "flac", "ogg", "aac") ->
            DownloadFileKind.AUDIO
        mime == "application/vnd.android.package-archive" || ext == "apk" || ext == "apks" || ext == "xapk" ->
            DownloadFileKind.APK
        ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz") ||
            mime.contains("zip") || mime.contains("compressed") || mime.contains("archive") ->
            DownloadFileKind.ARCHIVE
        ext in setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md", "json", "xml", "rtf", "epub") ||
            mime.startsWith("text/") || mime.contains("document") || mime.contains("spreadsheet") || mime.contains("presentation") ->
            DownloadFileKind.DOCUMENT
        else -> DownloadFileKind.OTHER
    }
}

fun formatFileSizeCompact(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> "${(safe / 1024.0).toInt().coerceAtLeast(1)} KB"
        safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}

fun selectRecentDockApps(
    apps: List<LaunchableApp>,
    pinnedKeys: Set<String>,
    usageStats: Map<String, AppUsageStat>,
    maxCount: Int
): List<LaunchableApp> {
    if (maxCount <= 0) return emptyList()
    return apps.asSequence()
        .filter { app ->
            !pinnedKeys.contains(app.stableKey) &&
                (usageStats[app.stableKey]?.lastLaunchedMillis ?: 0L) > 0L
        }
        .sortedByDescending { app ->
            usageStats[app.stableKey]?.lastLaunchedMillis ?: 0L
        }
        .take(maxCount)
        .toList()
}
