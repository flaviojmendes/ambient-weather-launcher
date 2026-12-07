package com.ambient.weatherlauncher.service

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import com.ambient.weatherlauncher.data.model.AiBackdropMetadata
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.repository.PreferencesStore
import com.ambient.weatherlauncher.ui.canvas.AmbientWeatherWallpaperRenderer
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.canvas.decodeSampledBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class LockWallpaperSyncOutcome {
    UPDATED,
    SKIPPED_ALREADY_UP_TO_DATE,
    SKIPPED_LIVE_WALLPAPER_ACTIVE,
    SKIPPED_NO_SOURCE,
    FAILED
}

internal fun buildLockWallpaperSyncSignature(
    backdropPath: String?,
    backdropLastModifiedMillis: Long,
    weather: WeatherSnapshot?,
    showWeatherOverlay: Boolean,
    widthPx: Int,
    heightPx: Int,
    languageTag: String
): String {
    val base = "${backdropPath.orEmpty()}|$backdropLastModifiedMillis|${widthPx}x$heightPx"
    return if (showWeatherOverlay && weather != null) {
        "$base|overlay=1|${weather.cityName}|${weather.tempCelsius.roundToInt()}|" +
            "${weather.weatherId}|${weather.tempMaxCelsius.roundToInt()}|" +
            "${weather.tempMinCelsius.roundToInt()}|$languageTag"
    } else {
        "$base|overlay=0"
    }
}

class LockScreenWallpaperSyncManager(
    context: Context,
    private val preferencesStore: PreferencesStore
) {
    private val appContext = context.applicationContext
    private val syncMutex = Mutex()
    private val renderer = AmbientWeatherWallpaperRenderer()

    fun isLiveWallpaperActiveOnLockScreen(): Boolean {
        val wm = WallpaperManager.getInstance(appContext) ?: return false
        val serviceComponent = ComponentName(appContext, AmbientWeatherWallpaperService::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val lockInfo = wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK)
            if (lockInfo != null) {
                lockInfo.component == serviceComponent
            } else {
                wm.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM)?.component == serviceComponent
            }
        } else {
            @Suppress("DEPRECATION")
            wm.wallpaperInfo?.component == serviceComponent
        }
    }

    fun isLiveWallpaperActiveOnHomeScreen(): Boolean {
        val wm = WallpaperManager.getInstance(appContext) ?: return false
        val serviceComponent = ComponentName(appContext, AmbientWeatherWallpaperService::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            wm.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM)?.component == serviceComponent
        } else {
            @Suppress("DEPRECATION")
            wm.wallpaperInfo?.component == serviceComponent
        }
    }

    fun buildLiveWallpaperChooserIntent(): Intent {
        val component = ComponentName(appContext, AmbientWeatherWallpaperService::class.java)
        val previewIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        }
        return if (previewIntent.resolveActivity(appContext.packageManager) != null) {
            previewIntent
        } else {
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        }
    }

    suspend fun syncStaticLockScreenIfNeeded(
        settings: LauncherSettings,
        weather: WeatherSnapshot?,
        backdrop: AiBackdropMetadata?,
        force: Boolean
    ): LockWallpaperSyncOutcome = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (!force && !settings.autoSyncLockScreenWallpaper) {
                return@withLock LockWallpaperSyncOutcome.SKIPPED_ALREADY_UP_TO_DATE
            }
            if (isLiveWallpaperActiveOnLockScreen()) {
                return@withLock LockWallpaperSyncOutcome.SKIPPED_LIVE_WALLPAPER_ACTIVE
            }

            val validFile = backdrop?.filePath
                ?.takeIf { settings.enableAiBackdrop && it.isNotBlank() }
                ?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }

            // Auto-sync waits until the AI scene is cached/generated unless AI backdrop is turned off
            if (!force && settings.enableAiBackdrop && validFile == null) {
                return@withLock LockWallpaperSyncOutcome.SKIPPED_NO_SOURCE
            }
            if (validFile == null && weather == null) {
                return@withLock LockWallpaperSyncOutcome.SKIPPED_NO_SOURCE
            }

            val wm = WallpaperManager.getInstance(appContext) ?: return@withLock LockWallpaperSyncOutcome.FAILED
            if (!wm.isSetWallpaperAllowed) {
                return@withLock LockWallpaperSyncOutcome.FAILED
            }

            val metrics = appContext.resources.displayMetrics
            val density = metrics.density.coerceIn(1f, 5f)
            val smallestWidthDp = minOf(metrics.widthPixels, metrics.heightPixels) / density
            val targetW: Int
            val targetH: Int
            if (smallestWidthDp < 600f) {
                // Phone lock screens always display in portrait orientation
                targetW = minOf(metrics.widthPixels, metrics.heightPixels).coerceIn(720, 2160)
                targetH = maxOf(metrics.widthPixels, metrics.heightPixels).coerceIn(720, 2560)
            } else {
                targetW = metrics.widthPixels.coerceIn(720, 2560)
                targetH = metrics.heightPixels.coerceIn(720, 2560)
            }

            val locale = appContext.resources.configuration.locales.let {
                if (!it.isEmpty) it[0] else Locale.getDefault()
            }
            val signature = buildLockWallpaperSyncSignature(
                backdropPath = validFile?.absolutePath,
                backdropLastModifiedMillis = validFile?.lastModified() ?: 0L,
                weather = weather,
                showWeatherOverlay = settings.lockScreenShowWeatherOverlay,
                widthPx = targetW,
                heightPx = targetH,
                languageTag = locale.toLanguageTag()
            )
            if (!force && preferencesStore.getLastLockWallpaperSignature() == signature) {
                return@withLock LockWallpaperSyncOutcome.SKIPPED_ALREADY_UP_TO_DATE
            }

            var decodedAi: Bitmap? = null
            var outputBitmap: Bitmap? = null
            try {
                decodedAi = validFile?.let { decodeSampledBitmap(it.absolutePath, maxDimension = 2048) }
                outputBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(outputBitmap)
                val palette = WeatherSkyPalettes.compute(weather, System.currentTimeMillis() / 1000L)
                renderer.renderFrame(
                    canvas = canvas,
                    widthPx = targetW,
                    heightPx = targetH,
                    density = density,
                    weather = weather,
                    palette = palette,
                    aiBitmap = decodedAi,
                    simulation = null,
                    showWeatherOverlay = settings.lockScreenShowWeatherOverlay,
                    locale = locale
                )
                wm.setBitmap(outputBitmap, null, true, WallpaperManager.FLAG_LOCK)
                preferencesStore.saveLastLockWallpaperSignature(signature)
                LockWallpaperSyncOutcome.UPDATED
            } catch (_: Throwable) {
                LockWallpaperSyncOutcome.FAILED
            } finally {
                decodedAi?.recycle()
                outputBitmap?.recycle()
            }
        }
    }
}
