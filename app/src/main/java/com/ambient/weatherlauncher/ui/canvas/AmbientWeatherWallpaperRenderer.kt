package com.ambient.weatherlauncher.ui.canvas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.ui.theme.appStrings
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class BitmapCropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

internal data class LockScreenOverlayLayout(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerRadius: Float
)

internal data class LockScreenWeatherSummary(
    val tempText: String,
    val conditionText: String,
    val metaText: String
)

internal fun computeCenterCropBounds(
    srcW: Int,
    srcH: Int,
    dstW: Int,
    dstH: Int
): BitmapCropRect = computeParallaxCropBounds(
    srcW = srcW,
    srcH = srcH,
    dstW = dstW,
    dstH = dstH,
    parallaxOffsetX = 0.5f,
    zoomProgress = 0f
)

internal fun computeParallaxCropBounds(
    srcW: Int,
    srcH: Int,
    dstW: Int,
    dstH: Int,
    parallaxOffsetX: Float = 0.5f,
    zoomProgress: Float = 0f
): BitmapCropRect {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) {
        return BitmapCropRect(0, 0, srcW.coerceAtLeast(1), srcH.coerceAtLeast(1))
    }
    val safeZoom = zoomProgress.coerceIn(0f, 1f)
    val safeParallax = parallaxOffsetX.coerceIn(0f, 1f)
    val zoomFactor = 1f + safeZoom * 0.06f

    val srcRatio = srcW.toDouble() / srcH.toDouble()
    val dstRatio = dstW.toDouble() / dstH.toDouble()

    val cropW: Int
    val cropH: Int
    if (srcRatio > dstRatio) {
        cropH = (srcH / zoomFactor).roundToInt().coerceIn(1, srcH)
        cropW = (cropH * dstRatio).roundToInt().coerceIn(1, srcW)
    } else {
        cropW = (srcW / zoomFactor).roundToInt().coerceIn(1, srcW)
        cropH = (cropW / dstRatio).roundToInt().coerceIn(1, srcH)
    }

    val excessW = (srcW - cropW).coerceAtLeast(0)
    val maxParallaxSpan = minOf(excessW, (srcW * 0.22f).roundToInt())
    val centeredLeft = excessW / 2
    val shiftX = ((safeParallax - 0.5f) * maxParallaxSpan).roundToInt()
    val left = (centeredLeft + shiftX).coerceIn(0, excessW)
    val excessH = (srcH - cropH).coerceAtLeast(0)
    val top = (excessH / 2).coerceIn(0, excessH)

    return BitmapCropRect(
        left = left,
        top = top,
        right = (left + cropW).coerceIn(left + 1, srcW),
        bottom = (top + cropH).coerceIn(top + 1, srcH)
    )
}

internal fun computeLockScreenOverlayLayout(
    widthPx: Int,
    heightPx: Int,
    density: Float
): LockScreenOverlayLayout {
    val safeW = widthPx.coerceAtLeast(320).toFloat()
    val safeH = heightPx.coerceAtLeast(320).toFloat()
    val d = density.coerceIn(1f, 5f)
    val isPortrait = safeH >= safeW
    val pillH = 74f * d
    val pillW = if (isPortrait) {
        minOf(safeW - 44f * d, 376f * d).coerceAtLeast(210f * d)
    } else {
        minOf(safeW * 0.42f, 396f * d).coerceAtLeast(240f * d)
    }

    val left: Float
    val top: Float
    if (isPortrait) {
        left = ((safeW - pillW) / 2f).coerceAtLeast(16f * d)
        // Positioned in the open band below Pixel lockscreen clock/notifications and above the ~72% fingerprint icon.
        top = (safeH * 0.56f - pillH / 2f).coerceIn(safeH * 0.44f, safeH * 0.61f - pillH / 2f)
    } else {
        left = 36f * d
        top = (safeH - pillH - 68f * d).coerceAtLeast(24f * d)
    }
    return LockScreenOverlayLayout(
        left = left,
        top = top,
        right = left + pillW,
        bottom = top + pillH,
        cornerRadius = 24f * d
    )
}

internal fun buildLockScreenWeatherSummary(
    weather: WeatherSnapshot,
    locale: Locale = Locale.getDefault()
): LockScreenWeatherSummary {
    val strings = appStrings(locale)
    val tempText = "${weather.tempCelsius.roundToInt()}°"
    val rawDesc = weather.weatherDescription.trim().ifBlank { weather.weatherMain.trim() }
    val conditionText = rawDesc.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
    }

    val nextRainPct = weather.hourlyForecast
        .firstOrNull()
        ?.precipitationProbability
        ?.times(100.0)
        ?.roundToInt()
        ?.takeIf { it >= 20 }

    val metaParts = buildList {
        if (weather.cityName.isNotBlank()) add(weather.cityName)
        add(strings.feelsLikeFmt(weather.feelsLikeCelsius.roundToInt()))
        add(strings.highLowFmt(weather.tempMaxCelsius.roundToInt(), weather.tempMinCelsius.roundToInt()))
        if (nextRainPct != null) add("☂ $nextRainPct%")
    }
    return LockScreenWeatherSummary(
        tempText = tempText,
        conditionText = conditionText,
        metaText = metaParts.joinToString(" • ")
    )
}

internal fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null

    val boundsOpts = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(path, boundsOpts)
    val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
    if (largest <= 0) return null

    var sampleSize = 1
    while (largest / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return runCatching {
        BitmapFactory.decodeFile(path, decodeOpts)
    }.getOrNull()
}

internal fun hasContinuousWeatherAnimation(
    weather: WeatherSnapshot?,
    palette: SkyPalette,
    hasAiImage: Boolean
): Boolean {
    val weatherId = weather?.weatherId ?: 800
    val cloudCoverage = weather?.cloudCoveragePercent ?: 15
    return weatherId in 200..599 ||
        weatherId in 600..699 ||
        weatherId in 701..781 ||
        palette.starVisibilityFactor > 0.02f ||
        palette.sunGlowFactor > 0.02f ||
        (!hasAiImage && cloudCoverage > 20)
}

internal class AmbientWeatherWallpaperRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val tempPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    private val conditionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 226, 236, 248)
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val srcRect = Rect()
    private val dstRect = RectF()
    private val pillRect = RectF()

    fun renderFrame(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        weather: WeatherSnapshot?,
        palette: SkyPalette,
        aiBitmap: Bitmap?,
        previousBitmap: Bitmap? = null,
        crossfadeProgress: Float = 1f,
        simulation: AtmosphereSimulationState? = null,
        showWeatherOverlay: Boolean = true,
        locale: Locale = Locale.getDefault(),
        parallaxOffsetX: Float = 0.5f,
        zoomProgress: Float = 0f,
        iconContrastScrimAlpha: Float = 0.16f,
        animationIntensity: Float = 1.0f
    ) {
        if (widthPx <= 0 || heightPx <= 0) return
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val safeParallaxX = parallaxOffsetX.coerceIn(0f, 1f)
        val safeZoom = zoomProgress.coerceIn(0f, 1f)
        val safeIconScrim = iconContrastScrimAlpha.coerceIn(0f, 0.45f)
        val safeAnimIntensity = animationIntensity.coerceIn(0.5f, 1.35f)

        // 1. Sky gradient background
        fillPaint.alpha = 255
        fillPaint.shader = LinearGradient(
            0f,
            0f,
            0f,
            h,
            intArrayOf(palette.top.toArgb(), palette.mid.toArgb(), palette.horizon.toArgb()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        // 2. AI Scene Backdrop (crossfaded & smoothly panned with Pixel Launcher parallax/zoom)
        val hasPrevious = previousBitmap != null && !previousBitmap.isRecycled && crossfadeProgress < 1f
        val hasCurrent = aiBitmap != null && !aiBitmap.isRecycled
        if (hasPrevious) {
            drawCroppedBitmap(canvas, previousBitmap!!, widthPx, heightPx, 255, safeParallaxX, safeZoom)
        }
        if (hasCurrent) {
            val alpha = if (hasPrevious) (crossfadeProgress.coerceIn(0f, 1f) * 255).roundToInt() else 255
            drawCroppedBitmap(canvas, aiBitmap!!, widthPx, heightPx, alpha, safeParallaxX, safeZoom)
        }
        val hasAiImage = hasCurrent || hasPrevious
        if (hasAiImage) {
            // Subtle lockscreen contrast scrims matching dashboard contrast without dimming center scene
            fillPaint.shader = LinearGradient(
                0f,
                0f,
                w,
                0f,
                intArrayOf(0x4D040814, 0x1F040814, 0x5A040814),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                h,
                intArrayOf(0x52040814, Color.TRANSPARENT, 0x6E040814),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
        }

        // Subtle icon-legibility scrim so Pixel Launcher app labels stay readable in bright scenes
        if (safeIconScrim > 0.005f) {
            fillPaint.shader = null
            fillPaint.color = colorWithAlpha(0xFF040814.toInt(), safeIconScrim)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }

        // 3. Weather particle atmosphere (stars, sun glare, clouds, mist, lightning, rain, snow)
        if (simulation != null) {
            drawAtmosphereParticles(
                canvas = canvas,
                w = w,
                h = h,
                density = density,
                weather = weather,
                palette = palette,
                simulation = simulation,
                hasAiImage = hasAiImage,
                parallaxOffsetX = safeParallaxX,
                animationIntensity = safeAnimIntensity
            )
        }

        // 4. Optional translucent weather summary pill for Lock Screen / Home
        if (showWeatherOverlay && weather != null) {
            drawWeatherOverlayPill(
                canvas = canvas,
                widthPx = widthPx,
                heightPx = heightPx,
                density = density,
                weather = weather,
                locale = locale
            )
        }
    }

    private fun drawCroppedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        dstW: Int,
        dstH: Int,
        alpha: Int,
        parallaxOffsetX: Float = 0.5f,
        zoomProgress: Float = 0f
    ) {
        if (alpha <= 0) return
        val crop = computeParallaxCropBounds(
            srcW = bitmap.width,
            srcH = bitmap.height,
            dstW = dstW,
            dstH = dstH,
            parallaxOffsetX = parallaxOffsetX,
            zoomProgress = zoomProgress
        )
        srcRect.set(crop.left, crop.top, crop.right, crop.bottom)
        dstRect.set(0f, 0f, dstW.toFloat(), dstH.toFloat())
        bitmapPaint.alpha = alpha.coerceIn(0, 255)
        canvas.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)
        bitmapPaint.alpha = 255
    }

    private fun wrapFraction(value: Float): Float {
        val m = value % 1f
        return if (m < 0f) m + 1f else m
    }

    private fun drawAtmosphereParticles(
        canvas: Canvas,
        w: Float,
        h: Float,
        density: Float,
        weather: WeatherSnapshot?,
        palette: SkyPalette,
        simulation: AtmosphereSimulationState,
        hasAiImage: Boolean,
        parallaxOffsetX: Float = 0.5f,
        animationIntensity: Float = 1.0f
    ) {
        val weatherId = weather?.weatherId ?: 800
        val cloudCoverage = weather?.cloudCoveragePercent ?: 15
        val windDeg = weather?.windDeg ?: 90
        val minDim = minOf(w, h)
        val maxDim = maxOf(w, h)
        val t = simulation.elapsedSeconds
        val parallaxShift = parallaxOffsetX - 0.5f

        if (palette.starVisibilityFactor > 0.02f) {
            val vis = palette.starVisibilityFactor * (if (hasAiImage) 0.72f else 1f) * animationIntensity.coerceIn(0.6f, 1.25f)
            for (star in simulation.stars) {
                val twinkle = 0.52f + 0.48f * sin(t * star.twinkleFreq + star.twinklePhase)
                val alpha = (star.baseAlpha * twinkle * vis).coerceIn(0f, 1f)
                if (alpha <= 0.02f) continue
                val cx = wrapFraction(star.xFrac - parallaxShift * 0.03f) * w
                val cy = star.yFrac * h
                val r = star.radiusPxBase * (density * 0.55f)
                if (star.hasGlow) {
                    val glowR = r * 4.2f
                    fillPaint.shader = RadialGradient(
                        cx,
                        cy,
                        glowR,
                        intArrayOf(colorWithAlpha(0xFFDCEBFF.toInt(), alpha * 0.42f), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(cx, cy, glowR, fillPaint)
                    fillPaint.shader = null
                }
                fillPaint.color = colorWithAlpha(0xFFF4F8FF.toInt(), alpha)
                canvas.drawCircle(cx, cy, r, fillPaint)
            }
        }

        if (palette.sunGlowFactor > 0.02f) {
            val glare = (palette.sunGlowFactor * (if (hasAiImage) 0.72f else 1f) * animationIntensity.coerceIn(0.65f, 1.25f)).coerceIn(0f, 1.2f)
            val pulse = 0.88f + 0.12f * sin(t * 0.65f)
            val cx = w * (0.56f - parallaxShift * 0.04f)
            val cy = h * 0.10f
            val outerR = (minDim * 0.62f * pulse).coerceAtLeast(16f)
            fillPaint.shader = RadialGradient(
                cx,
                cy,
                outerR,
                intArrayOf(
                    colorWithAlpha(0xFFFFF3C7.toInt(), (0.34f * glare).coerceAtMost(0.45f)),
                    colorWithAlpha(0xFFFFD885.toInt(), (0.18f * glare).coerceAtMost(0.28f)),
                    colorWithAlpha(0xFFFFBE66.toInt(), (0.07f * glare).coerceAtMost(0.12f)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.22f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, outerR, fillPaint)
            fillPaint.shader = null
        }

        if (!hasAiImage && cloudCoverage > 20) {
            val densityFactor = ((cloudCoverage - 20f) / 80f).coerceIn(0.15f, 1f)
            val visibleCount = (densityFactor * simulation.clouds.size).toInt().coerceIn(3, simulation.clouds.size)
            val tintArgb = palette.cloudTint.toArgb()
            for (i in 0 until visibleCount) {
                val cloud = simulation.clouds[i]
                val cx = (cloud.xFrac - parallaxShift * 0.08f) * w
                val cy = cloud.yFrac * h
                val cw = cloud.widthFrac * w
                val ch = cloud.heightFrac * h
                val alpha = (cloud.baseAlpha * (0.55f + 0.65f * densityFactor) * animationIntensity).coerceIn(0.04f, 0.42f)
                for (puff in cloud.puffs) {
                    val px = cx + puff.offsetXFrac * cw
                    val py = cy + puff.offsetYFrac * ch
                    val r = (puff.radiusXFrac * cw).coerceAtLeast(24f)
                    fillPaint.shader = RadialGradient(
                        px,
                        py,
                        r,
                        intArrayOf(colorWithAlpha(tintArgb, alpha), colorWithAlpha(tintArgb, alpha * 0.35f), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    dstRect.set(
                        px - puff.radiusXFrac * cw,
                        py - puff.radiusYFrac * ch,
                        px + puff.radiusXFrac * cw,
                        py + puff.radiusYFrac * ch
                    )
                    canvas.drawOval(dstRect, fillPaint)
                }
            }
            fillPaint.shader = null
        }

        if (weatherId in 701..781) {
            val tintArgb = palette.cloudTint.toArgb()
            for (band in simulation.mistBands) {
                val cx = (band.xFrac - parallaxShift * 0.09f) * w
                val cy = band.yFrac * h
                val bw = band.widthFrac * w
                val bh = band.heightFrac * h
                val r = (bw * 0.55f).coerceAtLeast(24f)
                fillPaint.shader = RadialGradient(
                    cx,
                    cy,
                    r,
                    intArrayOf(colorWithAlpha(tintArgb, (band.alpha * animationIntensity).coerceIn(0f, 0.55f)), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                dstRect.set(cx - bw * 0.5f, cy - bh * 0.5f, cx + bw * 0.5f, cy + bh * 0.5f)
                canvas.drawOval(dstRect, fillPaint)
            }
            fillPaint.shader = null
        }

        if (weatherId in 200..232 && simulation.lightningIntensity > 0.01f) {
            val intensity = simulation.lightningIntensity.coerceIn(0f, 1f)
            fillPaint.color = colorWithAlpha(0xFFD6E8FF.toInt(), intensity * 0.34f)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            val fx = simulation.lightningOriginXFrac * w
            val fy = h * 0.16f
            val r = (maxDim * 0.52f).coerceAtLeast(64f)
            fillPaint.shader = RadialGradient(
                fx,
                fy,
                r,
                intArrayOf(
                    colorWithAlpha(Color.WHITE, intensity * 0.62f),
                    colorWithAlpha(0xFFB5D4FF.toInt(), intensity * 0.25f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(fx, fy, r, fillPaint)
            fillPaint.shader = null

            if (intensity > 0.32f) {
                val boltAlpha = ((intensity - 0.25f) / 0.75f).coerceIn(0f, 1f)
                strokePaint.strokeCap = Paint.Cap.ROUND
                for (seg in simulation.lightningSegments) {
                    val x1 = seg.x1Frac * w
                    val y1 = seg.y1Frac * h
                    val x2 = seg.x2Frac * w
                    val y2 = seg.y2Frac * h
                    strokePaint.color = colorWithAlpha(0xFFB8DCFF.toInt(), boltAlpha * (if (seg.isBranch) 0.35f else 0.65f))
                    strokePaint.strokeWidth = (if (seg.isBranch) 2.5f else 5.5f) * density
                    canvas.drawLine(x1, y1, x2, y2, strokePaint)
                    strokePaint.color = colorWithAlpha(Color.WHITE, boltAlpha * (if (seg.isBranch) 0.6f else 0.95f))
                    strokePaint.strokeWidth = (if (seg.isBranch) 1.0f else 2.0f) * density
                    canvas.drawLine(x1, y1, x2, y2, strokePaint)
                }
            }
        }

        if (weatherId in 200..599) {
            val rawCount = simulation.rainCountFor(weatherId)
            val activeCount = (rawCount * animationIntensity).roundToInt().coerceIn(0, simulation.rainDrops.size)
            val windMs = simulation.smoothedWindSpeedMs.toDouble()
            val windRad = (windDeg * PI / 180.0).toFloat()
            val rawDirX = -sin(windRad)
            val dirX = if (abs(rawDirX) < 0.18f && windMs > 0.5) {
                if (cos(windRad) >= 0f) 0.22f else -0.22f
            } else {
                rawDirX
            }
            val tiltRatio = (dirX * (windMs.toFloat().coerceAtLeast(0f) * 0.035f)).coerceIn(-0.55f, 0.55f)
            strokePaint.strokeCap = Paint.Cap.ROUND
            for (i in 0 until activeCount) {
                val drop = simulation.rainDrops[i]
                val sx = wrapFraction(drop.xFrac - parallaxShift * 0.05f) * w
                val sy = drop.yFrac * h
                val len = drop.lengthPx * density * 0.65f
                strokePaint.color = colorWithAlpha(0xFFD6EAFF.toInt(), (drop.alpha * animationIntensity.coerceAtMost(1.2f)).coerceIn(0f, 0.95f))
                strokePaint.strokeWidth = drop.strokeWidthPx * (density * 0.55f)
                canvas.drawLine(sx, sy, sx + len * tiltRatio, sy + len, strokePaint)
            }
            strokePaint.strokeWidth = 1.1f * density
            for (splash in simulation.splashes) {
                if (!splash.active) continue
                val p = splash.progress.coerceIn(0f, 1f)
                val rx = splash.maxRadiusPx * density * 0.55f * (0.3f + p)
                val ry = rx * 0.28f
                val cx = wrapFraction(splash.xFrac - parallaxShift * 0.05f) * w
                val cy = splash.yFrac * h
                strokePaint.color = colorWithAlpha(0xFFD6EAFF.toInt(), (1f - p) * 0.42f)
                dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
                canvas.drawOval(dstRect, strokePaint)
            }
        }

        if (weatherId in 600..699) {
            val maxFlakes = (simulation.snowFlakes.size * animationIntensity).roundToInt().coerceIn(0, simulation.snowFlakes.size)
            for (i in 0 until maxFlakes) {
                val flake = simulation.snowFlakes[i]
                val cx = wrapFraction(flake.xFrac - parallaxShift * 0.05f) * w
                val cy = flake.yFrac * h
                val r = (2.6f * flake.radiusFactor * (density * 0.55f)).coerceAtLeast(1.5f)
                val shimmer = 0.85f + 0.15f * sin(t * flake.driftFreq + flake.phase)
                val alpha = (flake.baseAlpha * shimmer * animationIntensity.coerceAtMost(1.2f)).coerceIn(0.15f, 0.95f)
                fillPaint.color = colorWithAlpha(0xFFF6FAFF.toInt(), alpha)
                canvas.drawCircle(cx, cy, r, fillPaint)
            }
        }
    }

    private fun drawWeatherOverlayPill(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        weather: WeatherSnapshot,
        locale: Locale
    ) {
        val layout = computeLockScreenOverlayLayout(widthPx, heightPx, density)
        val summary = buildLockScreenWeatherSummary(weather, locale)
        pillRect.set(layout.left, layout.top, layout.right, layout.bottom)

        fillPaint.shader = null
        fillPaint.color = 0xB8081124.toInt()
        canvas.drawRoundRect(pillRect, layout.cornerRadius, layout.cornerRadius, fillPaint)

        strokePaint.strokeWidth = 1.2f * density
        strokePaint.color = 0x66FFFFFF
        canvas.drawRoundRect(pillRect, layout.cornerRadius, layout.cornerRadius, strokePaint)

        val padH = 18f * density
        tempPaint.textSize = 28f * density
        conditionPaint.textSize = 15f * density
        metaPaint.textSize = 12f * density

        val tempWidth = tempPaint.measureText(summary.tempText)
        val textLeft = pillRect.left + padH + tempWidth + 12f * density
        val maxTextWidth = (pillRect.right - padH - textLeft).coerceAtLeast(48f * density)

        val tempMetrics = tempPaint.fontMetrics
        val tempBaseline = pillRect.centerY() - (tempMetrics.ascent + tempMetrics.descent) / 2f
        canvas.drawText(summary.tempText, pillRect.left + padH, tempBaseline, tempPaint)

        val ellipsizedCondition = TextUtils.ellipsize(
            summary.conditionText,
            conditionPaint,
            maxTextWidth,
            TextUtils.TruncateAt.END
        )
        val ellipsizedMeta = TextUtils.ellipsize(
            summary.metaText,
            metaPaint,
            maxTextWidth,
            TextUtils.TruncateAt.END
        )

        val lineGap = 4f * density
        val condHeight = conditionPaint.descent() - conditionPaint.ascent()
        val metaHeight = metaPaint.descent() - metaPaint.ascent()
        val totalTextHeight = condHeight + metaHeight + lineGap
        val topTextY = pillRect.centerY() - totalTextHeight / 2f
        val condBaseline = topTextY - conditionPaint.ascent()
        val metaBaseline = topTextY + condHeight + lineGap - metaPaint.ascent()

        canvas.drawText(ellipsizedCondition, 0, ellipsizedCondition.length, textLeft, condBaseline, conditionPaint)
        canvas.drawText(ellipsizedMeta, 0, ellipsizedMeta.length, textLeft, metaBaseline, metaPaint)
    }

    private fun colorWithAlpha(rgbColor: Int, alphaFraction: Float): Int {
        val alpha = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (rgbColor and 0x00FFFFFF) or (alpha shl 24)
    }
}
