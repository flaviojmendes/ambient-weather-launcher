package com.ambient.weatherlauncher.service

import android.app.KeyguardManager
import android.app.WallpaperColors
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.ambient.weatherlauncher.WeatherLauncherApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.shouldShowLiveWallpaperOverlay
import com.ambient.weatherlauncher.ui.canvas.AmbientWeatherWallpaperRenderer
import com.ambient.weatherlauncher.ui.canvas.AtmosphereSimulationState
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.canvas.decodeSampledBitmap
import com.ambient.weatherlauncher.ui.canvas.hasContinuousWeatherAnimation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

class AmbientWeatherWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = AmbientWeatherEngine()

    private inner class AmbientWeatherEngine : Engine() {
        private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val simulation = AtmosphereSimulationState()
        private val renderer = AmbientWeatherWallpaperRenderer()

        private var renderJob: Job? = null
        private var periodicSyncJob: Job? = null
        private var currentSettings: LauncherSettings = LauncherSettings()
        private var currentWeather: WeatherSnapshot? = null
        private var loadedBackdropPath: String? = null
        private var currentBitmap: Bitmap? = null
        private var previousBitmap: Bitmap? = null
        private var crossfadeStartMs: Long = 0L

        private var targetParallaxX: Float = 0.5f
        private var smoothedParallaxX: Float = 0.5f
        private var targetZoom: Float = 0f
        private var smoothedZoom: Float = 0f

        private var surfaceReady: Boolean = false
        private var surfaceWidth: Int = 0
        private var surfaceHeight: Int = 0
        private var isEngineVisible: Boolean = false

        private val keyguardManager: KeyguardManager? by lazy {
            applicationContext.getSystemService(KeyguardManager::class.java)
        }
        private val powerManager: PowerManager? by lazy {
            applicationContext.getSystemService(PowerManager::class.java)
        }

        private val lockStateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (isEngineVisible && surfaceReady) {
                    restartRenderLoop()
                }
            }
        }
        private var lockReceiverRegistered: Boolean = false

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            val app = applicationContext as? WeatherLauncherApp ?: return

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    app,
                    lockStateReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                lockReceiverRegistered = true
            }

            engineScope.launch {
                app.liveWallpaperSyncCoordinator.syncIfStale()
            }

            engineScope.launch {
                combine(
                    app.preferencesStore.settingsFlow,
                    app.weatherRepository.cachedWeatherFlow,
                    app.aiBackdropRepository.cachedBackdropFlow
                ) { settings, weather, backdrop ->
                    Triple(settings, weather, backdrop)
                }.collect { (settings, weather, backdrop) ->
                    currentSettings = settings
                    currentWeather = weather

                    val nextPath = backdrop?.filePath
                        ?.takeIf { settings.enableAiBackdrop && it.isNotBlank() && File(it).exists() }
                    if (nextPath != loadedBackdropPath) {
                        loadedBackdropPath = nextPath
                        val decoded = if (nextPath != null) {
                            withContext(Dispatchers.IO) {
                                decodeSampledBitmap(nextPath, maxDimension = 2048)
                            }
                        } else {
                            null
                        }
                        previousBitmap?.let { oldPrev ->
                            if (oldPrev !== currentBitmap && !oldPrev.isRecycled) {
                                oldPrev.recycle()
                            }
                        }
                        previousBitmap = currentBitmap
                        currentBitmap = decoded
                        crossfadeStartMs = SystemClock.uptimeMillis()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            notifyColorsChanged()
                        }
                    }

                    if (isEngineVisible && surfaceReady) {
                        restartRenderLoop()
                    }
                }
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            if (isEngineVisible) {
                restartRenderLoop()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            if (isEngineVisible && surfaceReady) {
                restartRenderLoop()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            renderJob?.cancel()
            renderJob = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            val nextParallax = if (isPreview || !currentSettings.liveWallpaperParallaxEnabled || xOffsetStep <= 0f || xOffset.isNaN()) {
                0.5f
            } else {
                xOffset.coerceIn(0f, 1f)
            }
            if (abs(nextParallax - targetParallaxX) > 0.001f) {
                targetParallaxX = nextParallax
                if (isEngineVisible && surfaceReady && renderJob?.isActive != true) {
                    restartRenderLoop()
                }
            }
        }

        override fun onZoomChanged(zoom: Float) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                super.onZoomChanged(zoom)
            }
            val nextZoom = if (zoom.isNaN()) 0f else zoom.coerceIn(0f, 1f)
            if (abs(nextZoom - targetZoom) > 0.002f) {
                targetZoom = nextZoom
                if (isEngineVisible && surfaceReady && renderJob?.isActive != true) {
                    restartRenderLoop()
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isEngineVisible = visible
            if (visible) {
                if (surfaceReady) {
                    restartRenderLoop()
                }
                startPeriodicSync()
            } else {
                periodicSyncJob?.cancel()
                periodicSyncJob = null
                renderJob?.cancel()
                renderJob = null
            }
        }

        private fun startPeriodicSync() {
            val app = applicationContext as? WeatherLauncherApp ?: return
            periodicSyncJob?.cancel()
            periodicSyncJob = engineScope.launch {
                while (isActive && isEngineVisible) {
                    app.liveWallpaperSyncCoordinator.syncIfStale()
                    delay(BACKGROUND_SYNC_INTERVAL_MS)
                }
            }
        }

        @RequiresApi(Build.VERSION_CODES.O_MR1)
        override fun onComputeColors(): WallpaperColors {
            val bmp = currentBitmap
            if (bmp != null && !bmp.isRecycled) {
                return WallpaperColors.fromBitmap(bmp)
            }
            val palette = WeatherSkyPalettes.compute(currentWeather, System.currentTimeMillis() / 1000L)
            return WallpaperColors(
                Color.valueOf(palette.top.toArgb()),
                Color.valueOf(palette.mid.toArgb()),
                Color.valueOf(palette.horizon.toArgb())
            )
        }

        override fun onDestroy() {
            if (lockReceiverRegistered) {
                runCatching { applicationContext.unregisterReceiver(lockStateReceiver) }
                lockReceiverRegistered = false
            }
            periodicSyncJob?.cancel()
            periodicSyncJob = null
            renderJob?.cancel()
            engineScope.cancel()
            previousBitmap?.takeIf { !it.isRecycled }?.recycle()
            currentBitmap?.takeIf { !it.isRecycled }?.recycle()
            previousBitmap = null
            currentBitmap = null
            super.onDestroy()
        }

        private fun restartRenderLoop() {
            renderJob?.cancel()
            renderJob = engineScope.launch {
                var lastTickMs = SystemClock.uptimeMillis()
                while (isActive && isEngineVisible && surfaceReady && surfaceWidth > 0 && surfaceHeight > 0) {
                    val nowUptime = SystemClock.uptimeMillis()
                    val dtSec = ((nowUptime - lastTickMs) / 1000f).coerceIn(0.001f, 0.05f)
                    lastTickMs = nowUptime

                    val effectiveParallaxTarget = if (isPreview || !currentSettings.liveWallpaperParallaxEnabled) {
                        0.5f
                    } else {
                        targetParallaxX
                    }
                    val ease = (dtSec * 14f).coerceIn(0.15f, 1f)
                    smoothedParallaxX += (effectiveParallaxTarget - smoothedParallaxX) * ease
                    smoothedZoom += (targetZoom - smoothedZoom) * ease
                    if (abs(effectiveParallaxTarget - smoothedParallaxX) < 0.0015f) {
                        smoothedParallaxX = effectiveParallaxTarget
                    }
                    if (abs(targetZoom - smoothedZoom) < 0.0015f) {
                        smoothedZoom = targetZoom
                    }

                    val weather = currentWeather
                    val palette = WeatherSkyPalettes.compute(weather, System.currentTimeMillis() / 1000L)
                    simulation.step(
                        dtSeconds = dtSec,
                        weatherId = weather?.weatherId ?: 800,
                        cloudCoveragePercent = weather?.cloudCoveragePercent ?: 15,
                        windSpeedMs = weather?.windSpeedMs ?: 2.5,
                        windDeg = weather?.windDeg ?: 90
                    )

                    val crossfade = if (previousBitmap != null) {
                        ((nowUptime - crossfadeStartMs) / 900f).coerceIn(0f, 1f)
                    } else {
                        1f
                    }

                    val isLocked = keyguardManager?.isKeyguardLocked == true
                    val showOverlay = shouldShowLiveWallpaperOverlay(
                        mode = currentSettings.liveWallpaperOverlayMode,
                        isKeyguardLocked = isLocked
                    )

                    drawFrame(
                        palette = palette,
                        crossfadeProgress = crossfade,
                        showOverlay = showOverlay
                    )

                    if (crossfade >= 1f && previousBitmap != null) {
                        previousBitmap?.takeIf { it !== currentBitmap && !it.isRecycled }?.recycle()
                        previousBitmap = null
                    }

                    val isEasing = abs(effectiveParallaxTarget - smoothedParallaxX) >= 0.0015f ||
                        abs(targetZoom - smoothedZoom) >= 0.0015f
                    val keepAnimating = crossfade < 1f || isEasing || hasContinuousWeatherAnimation(
                        weather = weather,
                        palette = palette,
                        hasAiImage = currentBitmap != null
                    )
                    if (!keepAnimating) break
                    val frameDelayMs = when {
                        powerManager?.isPowerSaveMode == true -> 50L
                        isEasing || crossfade < 1f -> 16L
                        else -> 33L
                    }
                    delay(frameDelayMs)
                }
            }
        }

        private fun drawFrame(
            palette: com.ambient.weatherlauncher.ui.canvas.SkyPalette,
            crossfadeProgress: Float,
            showOverlay: Boolean
        ) {
            val holder = surfaceHolder ?: return
            var canvas: android.graphics.Canvas? = null
            try {
                canvas = holder.lockHardwareCanvas()
                if (canvas != null) {
                    val config = resources.configuration
                    val locale = if (!config.locales.isEmpty) config.locales[0] else Locale.getDefault()
                    renderer.renderFrame(
                        canvas = canvas,
                        widthPx = surfaceWidth,
                        heightPx = surfaceHeight,
                        density = resources.displayMetrics.density.coerceIn(1f, 5f),
                        weather = currentWeather,
                        palette = palette,
                        aiBitmap = currentBitmap,
                        previousBitmap = previousBitmap,
                        crossfadeProgress = crossfadeProgress,
                        simulation = simulation,
                        showWeatherOverlay = showOverlay,
                        locale = locale,
                        parallaxOffsetX = smoothedParallaxX,
                        zoomProgress = smoothedZoom,
                        iconContrastScrimAlpha = currentSettings.liveWallpaperIconContrastScrim,
                        animationIntensity = currentSettings.liveWallpaperAnimationIntensity
                    )
                }
            } catch (_: Throwable) {
                // Ignore transient surface teardown during lock/unlock transitions
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }

    companion object {
        private const val BACKGROUND_SYNC_INTERVAL_MS = 15L * 60_000L
    }
}
