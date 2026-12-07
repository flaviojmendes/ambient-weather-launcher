package com.ambient.weatherlauncher.data.repository

import android.Manifest
import android.app.DownloadManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.classifyDownloadKind
import com.ambient.weatherlauncher.data.model.isVisibleDownloadFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class RecentDownloadsRepository(private val context: Context) {

    private val appContext = context.applicationContext

    fun hasDownloadsAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun loadRecentDownloads(
        limit: Int = HomeDockConfig.MAX_RECENT_DOWNLOADS
    ): List<RecentDownloadItem> = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(1, 24)
        if (hasDownloadsAccess()) {
            val dirItems = loadFromDownloadsDirectory(safeLimit)
            if (dirItems.isNotEmpty()) {
                return@withContext dirItems
            }
        }
        loadFromMediaStoreFallback(safeLimit)
    }

    private fun loadFromDownloadsDirectory(limit: Int): List<RecentDownloadItem> {
        val downloadsDir = runCatching {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }.getOrNull() ?: return emptyList()
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) return emptyList()

        val files = runCatching { downloadsDir.listFiles()?.toList().orEmpty() }
            .getOrDefault(emptyList())
        return files.asSequence()
            .filter { file ->
                file.isFile && isVisibleDownloadFile(file.name, file.isDirectory)
            }
            .sortedByDescending { it.lastModified() }
            .take(limit)
            .map { file ->
                val ext = file.extension.lowercase(Locale.ROOT)
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                RecentDownloadItem(
                    id = file.absolutePath,
                    displayName = file.name,
                    filePath = file.absolutePath,
                    contentUriString = "",
                    mimeType = mime,
                    sizeBytes = file.length(),
                    lastModifiedMillis = file.lastModified(),
                    kind = classifyDownloadKind(file.name, mime)
                )
            }
            .toList()
    }

    private fun loadFromMediaStoreFallback(limit: Int): List<RecentDownloadItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        return runCatching {
            val items = mutableListOf<RecentDownloadItem>()
            val uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.MIME_TYPE,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_MODIFIED,
                MediaStore.Downloads.DATA
            )
            val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"
            appContext.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Downloads._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Downloads.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Downloads.SIZE)
                val modCol = cursor.getColumnIndex(MediaStore.Downloads.DATE_MODIFIED)
                val dataCol = cursor.getColumnIndex(MediaStore.Downloads.DATA)

                while (cursor.moveToNext() && items.size < limit) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val name = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: continue
                    if (!isVisibleDownloadFile(name, isDirectory = false)) continue
                    val rawMime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null).orEmpty()
                    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    val mime = rawMime.ifBlank {
                        MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                    }
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val modSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val contentUri = ContentUris.withAppendedId(uri, id)

                    items.add(
                        RecentDownloadItem(
                            id = contentUri.toString(),
                            displayName = name,
                            filePath = path,
                            contentUriString = contentUri.toString(),
                            mimeType = mime,
                            sizeBytes = size,
                            lastModifiedMillis = modSec * 1000L,
                            kind = classifyDownloadKind(name, mime)
                        )
                    )
                }
            }
            items
        }.getOrDefault(emptyList())
    }

    fun openDownloadItem(item: RecentDownloadItem): Boolean {
        val targetUri: Uri = runCatching {
            val file = item.filePath.takeIf { it.isNotBlank() }?.let(::File)
            if (file != null && file.exists()) {
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
            } else if (item.contentUriString.isNotBlank()) {
                Uri.parse(item.contentUriString)
            } else {
                return false
            }
        }.getOrNull() ?: return false

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(targetUri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrElse {
            val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, "*/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                appContext.startActivity(fallbackIntent)
                true
            }.getOrDefault(false)
        }
    }

    fun openSystemDownloadsFolder(): Boolean {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun buildGrantDownloadsAccessIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val packageIntent = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${appContext.packageName}")
        )
        if (packageIntent.resolveActivity(appContext.packageManager) != null) {
            return packageIntent
        }
        return Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
    }
}
