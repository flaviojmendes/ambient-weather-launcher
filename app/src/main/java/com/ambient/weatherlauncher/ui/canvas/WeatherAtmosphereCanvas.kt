package com.ambient.weatherlauncher.ui.canvas

import androidx.compose.ui.graphics.graphicsLayer as canvasGraphicsLayer

import android.content.Context
import android.graphics.Bitmap
import android.os.PowerManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.ui.theme.DeviceTiltState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adaptive frame pacing for [WeatherAtmosphereCanvas] to drastically cut GPU/CPU draw power
 * on 90Hz/120Hz displays while keeping precipitation and sky particles fluid:
 * - Power Saver: ~15fps (66ms)
 * - Active precipitation/storms (200..699): 30fps (33ms)
 * - Calm sky / clouds / stars / mist: 20fps (50ms)
 */
internal fun computeAtmosphereFrameIntervalNanos(
    weatherId: Int,
    isPowerSaveMode: Boolean
): Long = when {
    isPowerSaveMode -> 66_000_000L
    weatherId in 200..699 -> 33_000_000L
    else -> 50_000_000L
}

@Composable
fun WeatherAtmosphereCanvas(
    weather: WeatherSnapshot?,
    aiBackdropPath: String? = null,
    enableAiBackdrop: Boolean = true,
    parallaxOffsetX: Float = 0.5f,
    zoomProgress: Float = 0f,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    overrideNowEpochSec: Long? = null,
    tiltState: State<DeviceTiltState>? = null,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    val simulation = remember { AtmosphereSimulationState() }
    var frameNanosState by remember { mutableLongStateOf(0L) }

    val weatherId = weather?.weatherId ?: 800
    val cloudCoverage = weather?.cloudCoveragePercent ?: 15
    val windSpeedMs = weather?.windSpeedMs ?: 2.5
    val windDeg = weather?.windDeg ?: 90

    val activeBackdropPath = if (enableAiBackdrop) aiBackdropPath else null
    val decodedBackdrop by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = activeBackdropPath
    ) {
        if (activeBackdropPath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodeSampledBitmap(activeBackdropPath, maxDimension = 2048)?.asImageBitmap()
        }
    }

    val hasAiImage = decodedBackdrop != null
    val needsContinuousAnimation = remember(weather, overrideNowEpochSec, hasAiImage) {
        val epochSec = overrideNowEpochSec ?: (System.currentTimeMillis() / 1000L)
        val palette = WeatherSkyPalettes.compute(weather, epochSec)
        hasContinuousWeatherAnimation(
            weather = weather,
            palette = palette,
            hasAiImage = hasAiImage
        )
    }

    LaunchedEffect(
        lifecycleOwner,
        isActive,
        needsContinuousAnimation,
        weatherId,
        cloudCoverage,
        windSpeedMs,
        windDeg
    ) {
        if (!isActive || !needsContinuousAnimation) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastStepNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastStepNanos == 0L) {
                        lastStepNanos = frameNanos
                        frameNanosState = frameNanos
                    } else {
                        val elapsedNanos = frameNanos - lastStepNanos
                        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
                        val minIntervalNanos = computeAtmosphereFrameIntervalNanos(
                            weatherId = weatherId,
                            isPowerSaveMode = isPowerSave
                        )
                        if (elapsedNanos >= minIntervalNanos) {
                            val dt = (elapsedNanos / 1_000_000_000f).coerceIn(0f, 0.1f)
                            simulation.step(
                                dtSeconds = dt,
                                weatherId = weatherId,
                                cloudCoveragePercent = cloudCoverage,
                                windSpeedMs = windSpeedMs,
                                windDeg = windDeg
                            )
                            lastStepNanos = frameNanos
                            frameNanosState = frameNanos
                        }
                    }
                }
            }
        }
    }

    val fallbackTiltX = if (tiltX.isFinite()) tiltX.coerceIn(-1f, 1f) else 0f
    val fallbackTiltY = if (tiltY.isFinite()) tiltY.coerceIn(-1f, 1f) else 0f

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        // 1. Base procedural sky gradient (always present underneath for seamless transitions/fallback)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nowEpochSec = overrideNowEpochSec ?: (System.currentTimeMillis() / 1000L)
            val palette = WeatherSkyPalettes.compute(weather, nowEpochSec)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to palette.top,
                    0.52f to palette.mid,
                    1.0f to palette.horizon
                ),
                size = size
            )
        }

        // 2. Static AI-generated ambient backdrop (with seamless crossfade, back-plane spatial tilt parallax, and HUD contrast scrims)
        Crossfade(
            targetState = decodedBackdrop,
            animationSpec = tween(durationMillis = 1400),
            label = "aiBackdropCrossfade"
        ) { rawBitmap ->
            if (rawBitmap != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .canvasGraphicsLayer {
                                val liveTilt = tiltState?.value
                                val tx = (liveTilt?.tiltX ?: fallbackTiltX).coerceIn(-1f, 1f)
                                val ty = (liveTilt?.tiltY ?: fallbackTiltY).coerceIn(-1f, 1f)
                                val minDim = size.minDimension.coerceAtLeast(1f)
                                val backTravelPx = (minDim * 0.028f).coerceIn(16.dp.toPx(), 28.dp.toPx())
                                val overscale = (1f + (2f * backTravelPx) / minDim).coerceIn(1.05f, 1.14f)
                                scaleX = overscale
                                scaleY = overscale
                                translationX = -tx * backTravelPx
                                translationY = -ty * backTravelPx
                            }
                    ) {
                        val crop = computeParallaxCropBounds(
                            srcW = rawBitmap.width,
                            srcH = rawBitmap.height,
                            dstW = size.width.toInt().coerceAtLeast(1),
                            dstH = size.height.toInt().coerceAtLeast(1),
                            parallaxOffsetX = parallaxOffsetX,
                            zoomProgress = zoomProgress
                        )
                        drawImage(
                            image = rawBitmap,
                            srcOffset = androidx.compose.ui.unit.IntOffset(crop.left, crop.top),
                            srcSize = androidx.compose.ui.unit.IntSize(
                                (crop.right - crop.left).coerceAtLeast(1),
                                (crop.bottom - crop.top).coerceAtLeast(1)
                            ),
                            dstSize = androidx.compose.ui.unit.IntSize(
                                size.width.toInt().coerceAtLeast(1),
                                size.height.toInt().coerceAtLeast(1)
                            )
                        )
                    }

                    // Multi-stop horizontal + vertical scrim preserving center luminosity while ensuring crisp HUD contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0x61040814),
                                    0.44f to Color(0x2B040814),
                                    0.64f to Color(0x3D040814),
                                    1.0f to Color(0x7A040814)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x38040814),
                                    0.40f to Color.Transparent,
                                    1.0f to Color(0x66040814)
                                )
                            )
                    )
                }
            }
        }

        // 3. Foreground adaptive-FPS live weather particle engine (rain, snow, lightning, stars) with opposite deeper spatial parallax
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .canvasGraphicsLayer {
                    val liveTilt = tiltState?.value
                    val tx = (liveTilt?.tiltX ?: fallbackTiltX).coerceIn(-1f, 1f)
                    val ty = (liveTilt?.tiltY ?: fallbackTiltY).coerceIn(-1f, 1f)
                    val clampedParallax = parallaxOffsetX.coerceIn(0f, 1f)
                    val clampedZoom = zoomProgress.coerceIn(0f, 1f)
                    val fgTravelPx = 24.dp.toPx()
                    val minDim = size.minDimension.coerceAtLeast(1f)
                    val tiltOverscale = (2f * fgTravelPx / minDim).coerceIn(0.04f, 0.14f)
                    val baseScale = 1.08f + clampedZoom * 0.06f + tiltOverscale * 0.5f
                    scaleX = baseScale
                    scaleY = baseScale
                    translationX = (0.5f - clampedParallax) * size.width * 0.06f + tx * fgTravelPx
                    translationY = ty * fgTravelPx
                }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameNanosState
            val nowEpochSec = overrideNowEpochSec ?: (System.currentTimeMillis() / 1000L)
            val palette = WeatherSkyPalettes.compute(weather, nowEpochSec)

            // Clear night twinkling starfield
            if (palette.starVisibilityFactor > 0.02f) {
                drawStarfield(
                    simulation = simulation,
                    visibilityFactor = palette.starVisibilityFactor * (if (hasAiImage) 0.72f else 1f)
                )
            }

            // Clear day subtle radial sun-glare pulse in upper corner
            if (palette.sunGlowFactor > 0.02f) {
                drawSunGlare(
                    elapsedSeconds = simulation.elapsedSeconds,
                    sunGlowFactor = palette.sunGlowFactor * (if (hasAiImage) 0.75f else 1f)
                )
            }

            // Procedural drifting clouds only when no AI image is active (so AI sky & architecture stay clean)
            if (!hasAiImage && cloudCoverage > 20) {
                drawClouds(
                    simulation = simulation,
                    cloudCoverage = cloudCoverage,
                    tint = palette.cloudTint,
                    alphaMultiplier = 1f
                )
            }

            // Mist / haze bands (701..781)
            if (weatherId in 701..781) {
                drawMistBands(simulation, palette.cloudTint)
            }

            // Thunderstorm double-flash sky illumination & lightning bolt
            if (weatherId in 200..232 && simulation.lightningIntensity > 0.01f) {
                drawLightning(simulation)
            }

            // Wind-angled rain streaks & bottom splashes (200..599)
            if (weatherId in 200..599) {
                drawRainAndSplashes(simulation, weatherId, simulation.smoothedWindSpeedMs.toDouble(), windDeg)
            }

            // Multi-depth sinusoidal snowflakes (600..699)
            if (weatherId in 600..699) {
                drawSnowflakes(simulation)
            }

            if (!hasAiImage) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.28f)
                    ),
                    size = size
                )
            }
        }
    }
}

private fun DrawScope.drawStarfield(
    simulation: AtmosphereSimulationState,
    visibilityFactor: Float
) {
    val t = simulation.elapsedSeconds
    for (star in simulation.stars) {
        val twinkle = 0.52f + 0.48f * sin(t * star.twinkleFreq + star.twinklePhase)
        val alpha = (star.baseAlpha * twinkle * visibilityFactor).coerceIn(0f, 1f)
        if (alpha <= 0.02f) continue

        val center = Offset(star.xFrac * size.width, star.yFrac * size.height)
        val radius = star.radiusPxBase * (density * 0.55f)

        if (star.hasGlow) {
            val glowRadius = radius * 4.2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDCEBFF).copy(alpha = alpha * 0.42f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )
        }

        drawCircle(
            color = Color(0xFFF4F8FF).copy(alpha = alpha),
            radius = radius,
            center = center
        )
    }
}

private fun DrawScope.drawSunGlare(
    elapsedSeconds: Float,
    sunGlowFactor: Float
) {
    val pulse = 0.88f + 0.12f * sin(elapsedSeconds * 0.65f)
    val center = Offset(size.width * 0.56f, size.height * 0.10f)
    val outerRadius = size.minDimension * 0.62f * pulse

    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color(0xFFFFF3C7).copy(alpha = 0.36f * sunGlowFactor),
            0.22f to Color(0xFFFFD885).copy(alpha = 0.20f * sunGlowFactor),
            0.55f to Color(0xFFFFBE66).copy(alpha = 0.08f * sunGlowFactor),
            1.0f to Color.Transparent,
            center = center,
            radius = outerRadius
        ),
        radius = outerRadius,
        center = center
    )

    val coreRadius = size.minDimension * 0.14f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFCE6).copy(alpha = 0.45f * sunGlowFactor),
                Color.Transparent
            ),
            center = center,
            radius = coreRadius
        ),
        radius = coreRadius,
        center = center
    )
}

private fun DrawScope.drawClouds(
    simulation: AtmosphereSimulationState,
    cloudCoverage: Int,
    tint: Color,
    alphaMultiplier: Float = 1f
) {
    val densityFactor = ((cloudCoverage - 20f) / 80f).coerceIn(0.15f, 1f)
    val visibleCount = ((densityFactor * simulation.clouds.size).toInt()).coerceIn(3, simulation.clouds.size)

    for (i in 0 until visibleCount) {
        val cloud = simulation.clouds[i]
        val cx = cloud.xFrac * size.width
        val cy = cloud.yFrac * size.height
        val cw = cloud.widthFrac * size.width
        val ch = cloud.heightFrac * size.height
        val alpha = (cloud.baseAlpha * (0.55f + 0.65f * densityFactor) * alphaMultiplier)
            .coerceIn(0.04f, 0.38f)

        for (puff in cloud.puffs) {
            val puffCenter = Offset(
                x = cx + puff.offsetXFrac * cw,
                y = cy + puff.offsetYFrac * ch
            )
            val puffRadius = (puff.radiusXFrac * cw).coerceAtLeast(24f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tint.copy(alpha = alpha),
                        tint.copy(alpha = alpha * 0.35f),
                        Color.Transparent
                    ),
                    center = puffCenter,
                    radius = puffRadius
                ),
                topLeft = Offset(
                    puffCenter.x - puff.radiusXFrac * cw,
                    puffCenter.y - puff.radiusYFrac * ch
                ),
                size = Size(
                    puff.radiusXFrac * cw * 2f,
                    puff.radiusYFrac * ch * 2f
                )
            )
        }
    }
}

private fun DrawScope.drawMistBands(
    simulation: AtmosphereSimulationState,
    tint: Color
) {
    for (band in simulation.mistBands) {
        val cx = band.xFrac * size.width
        val cy = band.yFrac * size.height
        val bw = band.widthFrac * size.width
        val bh = band.heightFrac * size.height
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    tint.copy(alpha = band.alpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = bw * 0.55f
            ),
            topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
            size = Size(bw, bh)
        )
    }
}

private fun DrawScope.drawLightning(simulation: AtmosphereSimulationState) {
    val intensity = simulation.lightningIntensity.coerceIn(0f, 1f)
    val flashCenter = Offset(simulation.lightningOriginXFrac * size.width, size.height * 0.16f)

    drawRect(
        color = Color(0xFFD6E8FF).copy(alpha = intensity * 0.34f),
        size = size
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = intensity * 0.62f),
                Color(0xFFB5D4FF).copy(alpha = intensity * 0.25f),
                Color.Transparent
            ),
            center = flashCenter,
            radius = size.maxDimension * 0.52f
        ),
        radius = size.maxDimension * 0.52f,
        center = flashCenter
    )

    if (intensity > 0.32f) {
        val boltAlpha = ((intensity - 0.25f) / 0.75f).coerceIn(0f, 1f)
        for (seg in simulation.lightningSegments) {
            val start = Offset(seg.x1Frac * size.width, seg.y1Frac * size.height)
            val end = Offset(seg.x2Frac * size.width, seg.y2Frac * size.height)
            drawLine(
                color = Color(0xFFB8DCFF).copy(alpha = boltAlpha * (if (seg.isBranch) 0.35f else 0.65f)),
                start = start,
                end = end,
                strokeWidth = (if (seg.isBranch) 2.5f else 5.5f) * density,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = boltAlpha * (if (seg.isBranch) 0.6f else 0.95f)),
                start = start,
                end = end,
                strokeWidth = (if (seg.isBranch) 1.0f else 2.0f) * density,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawRainAndSplashes(
    simulation: AtmosphereSimulationState,
    weatherId: Int,
    windSpeedMs: Double,
    windDeg: Int
) {
    val activeCount = simulation.rainCountFor(weatherId)
    val windRad = (windDeg * PI / 180.0).toFloat()
    val rawDirX = -sin(windRad)
    val dirX = if (abs(rawDirX) < 0.18f && windSpeedMs > 0.5) {
        if (cos(windRad) >= 0f) 0.22f else -0.22f
    } else {
        rawDirX
    }
    val tiltRatio = (dirX * (windSpeedMs.toFloat().coerceAtLeast(0f) * 0.035f)).coerceIn(-0.55f, 0.55f)
    val rainColor = Color(0xFFD6EAFF)

    for (i in 0 until activeCount) {
        val drop = simulation.rainDrops[i]
        val startX = drop.xFrac * size.width
        val startY = drop.yFrac * size.height
        val len = drop.lengthPx * density * 0.65f
        val endX = startX + len * tiltRatio
        val endY = startY + len

        drawLine(
            color = rainColor.copy(alpha = drop.alpha),
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = drop.strokeWidthPx * (density * 0.55f),
            cap = StrokeCap.Round
        )
    }

    for (splash in simulation.splashes) {
        if (!splash.active) continue
        val p = splash.progress.coerceIn(0f, 1f)
        val alpha = (1f - p) * 0.42f
        val rx = splash.maxRadiusPx * density * 0.55f * (0.3f + p)
        val ry = rx * 0.28f
        val cx = splash.xFrac * size.width
        val cy = splash.yFrac * size.height

        drawOval(
            color = rainColor.copy(alpha = alpha),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.1.dp.toPx())
        )
    }
}

private fun DrawScope.drawSnowflakes(simulation: AtmosphereSimulationState) {
    val t = simulation.elapsedSeconds
    for (flake in simulation.snowFlakes) {
        val cx = flake.xFrac * size.width
        val cy = flake.yFrac * size.height
        val radius = (2.6f * flake.radiusFactor * (density * 0.55f)).coerceAtLeast(1.5f)
        val shimmer = 0.85f + 0.15f * sin(t * flake.driftFreq + flake.phase)
        val alpha = (flake.baseAlpha * shimmer).coerceIn(0.15f, 0.92f)

        if (flake.radiusFactor > 1.0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 2.4f
                ),
                radius = radius * 2.4f,
                center = Offset(cx, cy)
            )
        }

        drawCircle(
            color = Color(0xFFF6FAFF).copy(alpha = alpha),
            radius = radius,
            center = Offset(cx, cy)
        )
    }
}
