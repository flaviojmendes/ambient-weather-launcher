package com.ambient.weatherlauncher.ui.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.circularTimeDeltaSec
import com.ambient.weatherlauncher.data.model.computeSolarLocalSeconds
import com.ambient.weatherlauncher.data.model.defaultAmbientTimeCondition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SkyPhase {
    DAWN,
    DAY,
    SUNSET,
    NIGHT
}

data class SkyPalette(
    val top: Color,
    val mid: Color,
    val horizon: Color,
    val phase: SkyPhase,
    val nightFactor: Float,
    val sunGlowFactor: Float,
    val starVisibilityFactor: Float,
    val cloudTint: Color
)

object WeatherSkyPalettes {
    private val DawnTop = Color(0xFF171C47)
    private val DawnMid = Color(0xFF5D3B6D)
    private val DawnHorizon = Color(0xFFF3A26D)

    private val DayClearTop = Color(0xFF1252A3)
    private val DayClearMid = Color(0xFF2D7ED4)
    private val DayClearHorizon = Color(0xFF7EC5F6)

    private val DayOvercastTop = Color(0xFF394554)
    private val DayOvercastMid = Color(0xFF546375)
    private val DayOvercastHorizon = Color(0xFF7B8B9C)

    private val SunsetTop = Color(0xFF271547)
    private val SunsetMid = Color(0xFF8C3161)
    private val SunsetHorizon = Color(0xFFEE8A36)

    private val NightTop = Color(0xFF060B19)
    private val NightMid = Color(0xFF0A1328)
    private val NightHorizon = Color(0xFF0F1C38)

    private val StormTopTint = Color(0xFF0D1426)

    private const val TWILIGHT_HALF_WINDOW_SEC = 2700f // +/- 45 minutes

    fun compute(weather: WeatherSnapshot?, nowEpochSec: Long): SkyPalette {
        val solar = if (weather != null) {
            computeSolarLocalSeconds(
                nowEpochSec = nowEpochSec,
                sunriseTimestampSec = weather.sunriseTimestampSec,
                sunsetTimestampSec = weather.sunsetTimestampSec,
                timezoneOffsetSec = weather.timezoneOffsetSec
            )
        } else {
            defaultAmbientTimeCondition(nowEpochSec)
        }

        val cloudCoverage = weather?.cloudCoveragePercent ?: 15
        val weatherId = weather?.weatherId ?: 800
        val isStorm = weatherId in 200..232
        val isHeavyRain = weatherId in 502..504 || weatherId == 522

        // Overcast desaturation ramps smoothly when clouds > 60%, full slate above 75%.
        val overcastFactor = ((cloudCoverage - 55f) / 25f).coerceIn(0f, 1f)
        val dayTop = lerp(DayClearTop, DayOvercastTop, overcastFactor)
        val dayMid = lerp(DayClearMid, DayOvercastMid, overcastFactor)
        val dayHorizon = lerp(DayClearHorizon, DayOvercastHorizon, overcastFactor)

        // Signed offset from sunrise / sunset: negative before, positive after.
        val sinceSunriseSec = -circularTimeDeltaSec(solar.nowSec, solar.sunriseSec).toFloat()
        val sinceSunsetSec = -circularTimeDeltaSec(solar.nowSec, solar.sunsetSec).toFloat()

        var top: Color
        var mid: Color
        var horizon: Color
        val phase: SkyPhase
        val nightFactor: Float

        when {
            kotlin.math.abs(sinceSunriseSec) <= TWILIGHT_HALF_WINDOW_SEC -> {
                phase = SkyPhase.DAWN
                if (sinceSunriseSec < 0f) {
                    val t = smoothStep(((sinceSunriseSec + TWILIGHT_HALF_WINDOW_SEC) / TWILIGHT_HALF_WINDOW_SEC))
                    top = lerp(NightTop, DawnTop, t)
                    mid = lerp(NightMid, DawnMid, t)
                    horizon = lerp(NightHorizon, DawnHorizon, t)
                    nightFactor = 1f - 0.55f * t
                } else {
                    val t = smoothStep(sinceSunriseSec / TWILIGHT_HALF_WINDOW_SEC)
                    top = lerp(DawnTop, dayTop, t)
                    mid = lerp(DawnMid, dayMid, t)
                    horizon = lerp(DawnHorizon, dayHorizon, t)
                    nightFactor = 0.45f * (1f - t)
                }
            }

            kotlin.math.abs(sinceSunsetSec) <= TWILIGHT_HALF_WINDOW_SEC -> {
                phase = SkyPhase.SUNSET
                if (sinceSunsetSec < 0f) {
                    val t = smoothStep((sinceSunsetSec + TWILIGHT_HALF_WINDOW_SEC) / TWILIGHT_HALF_WINDOW_SEC)
                    top = lerp(dayTop, SunsetTop, t)
                    mid = lerp(dayMid, SunsetMid, t)
                    horizon = lerp(dayHorizon, SunsetHorizon, t)
                    nightFactor = 0.35f * t
                } else {
                    val t = smoothStep(sinceSunsetSec / TWILIGHT_HALF_WINDOW_SEC)
                    top = lerp(SunsetTop, NightTop, t)
                    mid = lerp(SunsetMid, NightMid, t)
                    horizon = lerp(SunsetHorizon, NightHorizon, t)
                    nightFactor = 0.35f + 0.65f * t
                }
            }

            solar.isNight -> {
                phase = SkyPhase.NIGHT
                top = NightTop
                mid = NightMid
                horizon = NightHorizon
                nightFactor = 1f
            }

            else -> {
                phase = SkyPhase.DAY
                top = dayTop
                mid = dayMid
                horizon = dayHorizon
                nightFactor = 0f
            }
        }

        // Mute dawn/sunset saturation during heavy overcast (> 75%)
        if (overcastFactor > 0.2f && (phase == SkyPhase.DAWN || phase == SkyPhase.SUNSET)) {
            val mute = overcastFactor * 0.55f
            top = lerp(top, DayOvercastTop, mute)
            mid = lerp(mid, DayOvercastMid, mute)
            horizon = lerp(horizon, DayOvercastHorizon, mute)
        }

        // Darken sky slightly for active thunderstorms or torrential rain
        if (isStorm || isHeavyRain) {
            val stormDarken = if (isStorm) 0.45f else 0.25f
            top = lerp(top, StormTopTint, stormDarken)
            mid = lerp(mid, NightMid, stormDarken * 0.85f)
            horizon = lerp(horizon, DayOvercastTop, stormDarken * 0.6f)
        }

        val clearDayWeight = (1f - nightFactor) * (1f - overcastFactor)
        val sunGlowFactor = if (weatherId == 800 || (weatherId == 801 && cloudCoverage <= 25)) {
            clearDayWeight.coerceIn(0f, 1f)
        } else {
            0f
        }

        val starClearWeight = if (weatherId == 800 || cloudCoverage < 35) {
            (1f - (cloudCoverage / 45f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        val starVisibilityFactor = (nightFactor * starClearWeight).coerceIn(0f, 1f)

        val cloudTint = when (phase) {
            SkyPhase.DAWN -> lerp(Color(0xFFD8B8CC), Color(0xFFF6D5C0), 0.5f)
            SkyPhase.SUNSET -> lerp(Color(0xFF9C7297), Color(0xFFEBA888), 0.45f)
            SkyPhase.NIGHT -> Color(0xFF3E5073)
            SkyPhase.DAY -> lerp(Color(0xFFF5F9FF), Color(0xFFB3C0CF), overcastFactor)
        }

        return SkyPalette(
            top = top,
            mid = mid,
            horizon = horizon,
            phase = phase,
            nightFactor = nightFactor,
            sunGlowFactor = sunGlowFactor,
            starVisibilityFactor = starVisibilityFactor,
            cloudTint = cloudTint
        )
    }

    private fun smoothStep(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }
}

class StarParticle(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPxBase: Float,
    val baseAlpha: Float,
    val twinkleFreq: Float,
    val twinklePhase: Float,
    val hasGlow: Boolean
)

class CloudEntity(
    var xFrac: Float,
    val yFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val depthSpeedFactor: Float,
    val baseAlpha: Float,
    val puffs: List<CloudPuff>
)

data class CloudPuff(
    val offsetXFrac: Float,
    val offsetYFrac: Float,
    val radiusXFrac: Float,
    val radiusYFrac: Float
)

class RainDropParticle(
    var xFrac: Float,
    var yFrac: Float,
    val speedFracPerSec: Float,
    val lengthPx: Float,
    val alpha: Float,
    val strokeWidthPx: Float
)

class SplashRing(
    var active: Boolean = false,
    var xFrac: Float = 0f,
    var yFrac: Float = 0.97f,
    var progress: Float = 0f,
    var maxRadiusPx: Float = 16f
)

class SnowFlakeParticle(
    var xFrac: Float,
    var yFrac: Float,
    val fallSpeedFracPerSec: Float,
    val radiusFactor: Float,
    val baseAlpha: Float,
    val driftAmplitudeFrac: Float,
    val driftFreq: Float,
    val phase: Float
)

class MistBand(
    var xFrac: Float,
    val yFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val speedFactor: Float,
    val alpha: Float
)

class LightningBoltSegment(
    val x1Frac: Float,
    val y1Frac: Float,
    val x2Frac: Float,
    val y2Frac: Float,
    val isBranch: Boolean
)

class AtmosphereSimulationState {
    private val random = Random(42_026)

    var elapsedSeconds: Float = 0f
        private set

    var currentWindDirX: Float = 0.35f
        private set

    var smoothedWindSpeedMs: Float = 0f
        private set
    private var windInitialized: Boolean = false

    val stars: List<StarParticle> = List(115) { idx ->
        StarParticle(
            xFrac = random.nextFloat(),
            yFrac = random.nextFloat() * 0.72f,
            radiusPxBase = if (idx % 7 == 0) 2.4f + random.nextFloat() * 1.4f else 1.0f + random.nextFloat() * 1.4f,
            baseAlpha = 0.35f + random.nextFloat() * 0.65f,
            twinkleFreq = 0.8f + random.nextFloat() * 2.2f,
            twinklePhase = random.nextFloat() * (2f * PI.toFloat()),
            hasGlow = idx % 6 == 0
        )
    }

    val clouds: List<CloudEntity> = List(12) { idx ->
        val puffCount = 4 + (idx % 3)
        val puffs = List(puffCount) { p ->
            val t = p.toFloat() / (puffCount - 1).coerceAtLeast(1)
            CloudPuff(
                offsetXFrac = (t - 0.5f) * 0.72f,
                offsetYFrac = (random.nextFloat() - 0.5f) * 0.24f,
                radiusXFrac = 0.24f + random.nextFloat() * 0.16f,
                radiusYFrac = 0.34f + random.nextFloat() * 0.22f
            )
        }
        CloudEntity(
            xFrac = random.nextFloat() * 1.4f - 0.2f,
            yFrac = 0.05f + random.nextFloat() * 0.40f,
            widthFrac = 0.22f + random.nextFloat() * 0.22f,
            heightFrac = 0.08f + random.nextFloat() * 0.07f,
            depthSpeedFactor = 0.45f + (idx % 4) * 0.22f,
            baseAlpha = 0.14f + random.nextFloat() * 0.14f,
            puffs = puffs
        )
    }

    val rainDrops: List<RainDropParticle> = List(240) { idx ->
        val depth = (idx % 3) / 2f
        RainDropParticle(
            xFrac = random.nextFloat(),
            yFrac = random.nextFloat(),
            speedFracPerSec = 0.75f + depth * 0.55f + random.nextFloat() * 0.25f,
            lengthPx = 18f + depth * 20f + random.nextFloat() * 12f,
            alpha = 0.18f + depth * 0.22f,
            strokeWidthPx = 1.1f + depth * 1.1f
        )
    }

    val splashes: Array<SplashRing> = Array(36) { SplashRing() }
    private var nextSplashIndex = 0

    val snowFlakes: List<SnowFlakeParticle> = List(115) { idx ->
        val depth = (idx % 3) / 2f
        SnowFlakeParticle(
            xFrac = random.nextFloat(),
            yFrac = random.nextFloat(),
            fallSpeedFracPerSec = 0.045f + depth * 0.045f + random.nextFloat() * 0.02f,
            radiusFactor = 0.55f + depth * 0.75f,
            baseAlpha = 0.35f + depth * 0.45f,
            driftAmplitudeFrac = 0.008f + random.nextFloat() * 0.015f,
            driftFreq = 0.7f + random.nextFloat() * 1.1f,
            phase = random.nextFloat() * (2f * PI.toFloat())
        )
    }

    val mistBands: List<MistBand> = List(6) { idx ->
        MistBand(
            xFrac = random.nextFloat() * 1.4f - 0.2f,
            yFrac = 0.25f + idx * 0.11f,
            widthFrac = 0.55f + random.nextFloat() * 0.35f,
            heightFrac = 0.12f + random.nextFloat() * 0.06f,
            speedFactor = 0.4f + random.nextFloat() * 0.4f,
            alpha = 0.07f + random.nextFloat() * 0.06f
        )
    }

    // Lightning state
    private var lightningCooldownSec: Float = 6f + random.nextFloat() * 8f
    private var lightningElapsedSec: Float = -1f
    var lightningIntensity: Float = 0f
        private set
    var lightningOriginXFrac: Float = 0.35f
        private set
    var lightningSegments: List<LightningBoltSegment> = emptyList()
        private set

    fun step(
        dtSeconds: Float,
        weatherId: Int,
        cloudCoveragePercent: Int,
        windSpeedMs: Double,
        windDeg: Int
    ) {
        val clampedDt = dtSeconds.coerceIn(0.001f, 0.05f)
        elapsedSeconds += clampedDt

        val targetWindMs = windSpeedMs.toFloat().coerceIn(0f, 35f)
        if (!windInitialized) {
            smoothedWindSpeedMs = targetWindMs
            windInitialized = true
        } else {
            val blend = (clampedDt * 2.5f).coerceIn(0f, 1f)
            smoothedWindSpeedMs += (targetWindMs - smoothedWindSpeedMs) * blend
        }
        val effectiveWindMs = smoothedWindSpeedMs

        val windRad = (windDeg * PI / 180.0).toFloat()
        // Meteorological windDeg is FROM direction; horizontal screen flow follows -sin(windDeg)
        // with a small base component when wind is nearly due North/South so tilt remains legible.
        val rawDirX = -sin(windRad)
        val dirX = if (kotlin.math.abs(rawDirX) < 0.18f && effectiveWindMs > 0.2f) {
            if (cos(windRad) >= 0f) 0.22f else -0.22f
        } else {
            rawDirX
        }
        currentWindDirX = if (kotlin.math.abs(dirX) < 0.12f) {
            if (cos(windRad) >= 0f) 0.25f else -0.25f
        } else {
            dirX
        }
        val dirSign = if (currentWindDirX >= 0f) 1f else -1f

        // Procedural clouds drift continuously proportional to wind speed when cloud coverage > 20%
        if (cloudCoveragePercent > 20) {
            val cloudBaseSpeed = (effectiveWindMs * 0.0018f) * dirSign
            for (cloud in clouds) {
                cloud.xFrac += cloudBaseSpeed * cloud.depthSpeedFactor * clampedDt
                if (cloud.xFrac > 1.25f) cloud.xFrac = -cloud.widthFrac - 0.15f
                if (cloud.xFrac < -cloud.widthFrac - 0.25f) cloud.xFrac = 1.15f
            }
        }

        // Rain & Drizzle (weatherId 200..599)
        val hasRain = weatherId in 200..599
        if (hasRain) {
            val activeCount = rainCountFor(weatherId)
            val horizontalDriftPerSec = dirX * (effectiveWindMs * 0.032f).coerceAtMost(0.60f)
            for (i in 0 until activeCount) {
                val drop = rainDrops[i]
                drop.yFrac += drop.speedFracPerSec * clampedDt
                drop.xFrac += horizontalDriftPerSec * clampedDt

                if (drop.xFrac > 1.08f) drop.xFrac -= 1.16f
                if (drop.xFrac < -0.08f) drop.xFrac += 1.16f

                if (drop.yFrac >= 0.965f) {
                    if (drop.xFrac in 0.02f..0.98f && random.nextFloat() < 0.35f) {
                        spawnSplash(drop.xFrac)
                    }
                    drop.yFrac = -0.05f - random.nextFloat() * 0.12f
                    drop.xFrac = random.nextFloat()
                }
            }
            for (splash in splashes) {
                if (splash.active) {
                    splash.progress += clampedDt * 3.1f
                    if (splash.progress >= 1f) {
                        splash.active = false
                    }
                }
            }
        }

        // Thunderstorm double-flash lightning (weatherId 200..232)
        if (weatherId in 200..232) {
            updateLightning(clampedDt)
        } else {
            lightningIntensity = 0f
            lightningElapsedSec = -1f
        }

        // Snow (weatherId 600..699)
        if (weatherId in 600..699) {
            val windDrift = dirX * effectiveWindMs * 0.0085f
            for (flake in snowFlakes) {
                flake.yFrac += flake.fallSpeedFracPerSec * clampedDt
                val sway = sin(elapsedSeconds * flake.driftFreq + flake.phase) * flake.driftAmplitudeFrac
                flake.xFrac += (windDrift + sway) * clampedDt
                if (flake.xFrac > 1.05f) flake.xFrac -= 1.1f
                if (flake.xFrac < -0.05f) flake.xFrac += 1.1f
                if (flake.yFrac > 1.03f) {
                    flake.yFrac = -0.03f
                    flake.xFrac = random.nextFloat()
                }
            }
        }

        // Mist / Fog (weatherId 701..781) — drifts along wind direction scaled by current wind speed
        if (weatherId in 701..781) {
            val mistSpeed = dirSign * (effectiveWindMs * 0.0016f)
            for (band in mistBands) {
                band.xFrac += mistSpeed * band.speedFactor * clampedDt
                if (band.xFrac > 1.25f) band.xFrac = -band.widthFrac - 0.15f
                if (band.xFrac < -band.widthFrac - 0.25f) band.xFrac = 1.15f
            }
        }
    }

    fun rainCountFor(weatherId: Int): Int {
        return when (weatherId) {
            in 502..504, 522, 531, 202, 212, 232 -> 240
            in 200..231, 501, 521, 312, 314 -> 165
            in 300..321 -> 80
            else -> 125
        }
    }

    private fun spawnSplash(xFrac: Float) {
        val ring = splashes[nextSplashIndex]
        nextSplashIndex = (nextSplashIndex + 1) % splashes.size
        ring.active = true
        ring.xFrac = xFrac
        ring.yFrac = 0.955f + random.nextFloat() * 0.035f
        ring.progress = 0f
        ring.maxRadiusPx = 10f + random.nextFloat() * 14f
    }

    private fun updateLightning(dtSeconds: Float) {
        if (lightningElapsedSec < 0f) {
            lightningCooldownSec -= dtSeconds
            if (lightningCooldownSec <= 0f) {
                lightningElapsedSec = 0f
                lightningCooldownSec = 6f + random.nextFloat() * 8f // 6..14 seconds
                lightningOriginXFrac = 0.15f + random.nextFloat() * 0.55f
                lightningSegments = generateLightningBolt(lightningOriginXFrac)
            }
            lightningIntensity = 0f
            return
        }

        lightningElapsedSec += dtSeconds
        val t = lightningElapsedSec
        lightningIntensity = when {
            t < 0.06f -> (t / 0.06f) * 0.82f
            t < 0.13f -> 0.82f - ((t - 0.06f) / 0.07f) * 0.68f
            t < 0.20f -> 0.14f + ((t - 0.13f) / 0.07f) * 0.86f
            t < 0.68f -> exp(-(t - 0.20f) * 6.8f).coerceIn(0f, 1f)
            else -> {
                lightningElapsedSec = -1f
                0f
            }
        }
    }

    private fun generateLightningBolt(startX: Float): List<LightningBoltSegment> {
        val segments = mutableListOf<LightningBoltSegment>()
        var curX = startX
        var curY = 0.02f
        val steps = 8
        for (i in 0 until steps) {
            val nextY = curY + 0.045f + random.nextFloat() * 0.03f
            val nextX = (curX + (random.nextFloat() - 0.5f) * 0.07f).coerceIn(0.05f, 0.95f)
            segments.add(LightningBoltSegment(curX, curY, nextX, nextY, isBranch = false))

            if (i in 1..4 && random.nextFloat() < 0.55f) {
                val branchEndX = (nextX + (if (random.nextBoolean()) 1f else -1f) * (0.04f + random.nextFloat() * 0.05f))
                    .coerceIn(0.03f, 0.97f)
                val branchEndY = nextY + 0.04f + random.nextFloat() * 0.05f
                segments.add(LightningBoltSegment(nextX, nextY, branchEndX, branchEndY, isBranch = true))
            }
            curX = nextX
            curY = nextY
        }
        return segments
    }
}
