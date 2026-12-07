package com.ambient.weatherlauncher.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.formatWindCompass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class SensorNeed {
    BAROMETER,
    LIGHT,
    ORIENTATION,
    MAGNETOMETER,
    MOTION,
    AMBIENT_CLIMATE
}

fun sensorNeedsForWidgetKind(kind: WeatherWidgetKind): Set<SensorNeed> = when (kind) {
    WeatherWidgetKind.MINI_ALTITUDE_FREEZE -> setOf(SensorNeed.BAROMETER)
    WeatherWidgetKind.MINI_BARO_PRESSURE -> setOf(SensorNeed.BAROMETER)
    WeatherWidgetKind.MINI_AIR_DENSITY -> setOf(SensorNeed.BAROMETER, SensorNeed.AMBIENT_CLIMATE)
    WeatherWidgetKind.MINI_COMPASS_WIND -> setOf(SensorNeed.ORIENTATION)
    WeatherWidgetKind.MINI_LUX_SOLAR -> setOf(SensorNeed.LIGHT)
    WeatherWidgetKind.MINI_THERMAL_COMFORT -> setOf(SensorNeed.AMBIENT_CLIMATE)
    WeatherWidgetKind.MINI_INCLINOMETER -> setOf(SensorNeed.ORIENTATION)
    WeatherWidgetKind.MINI_MAGNETOMETER -> setOf(SensorNeed.MAGNETOMETER)
    WeatherWidgetKind.MINI_MOTION_GFORCE -> setOf(SensorNeed.MOTION)
    else -> emptySet()
}

data class DeviceSensorSnapshot(
    val hasBarometer: Boolean = false,
    val pressureHpa: Float? = null,
    val sessionBaselinePressureHpa: Float? = null,
    val gpsAltitudeMeters: Double? = null,
    val hasLightSensor: Boolean = false,
    val ambientLux: Float? = null,
    val hasOrientationSensor: Boolean = false,
    val azimuthDeg: Int? = null,
    val pitchDeg: Float? = null,
    val rollDeg: Float? = null,
    val hasMagnetometer: Boolean = false,
    val magneticFieldUt: Float? = null,
    val hasAccelerometer: Boolean = false,
    val gForce: Float? = null,
    val peakGForce: Float? = null,
    val linearAccelMs2: Float? = null,
    val hasAmbientTempSensor: Boolean = false,
    val ambientTempCelsius: Float? = null,
    val hasAmbientHumiditySensor: Boolean = false,
    val ambientHumidityPercent: Float? = null
) {
    companion object {
        val EMPTY = DeviceSensorSnapshot()
    }
}

enum class FreezingZone {
    ABOVE_FREEZING,
    FREEZE_ZONE,
    COLD_APPROACH,
    SAFE_MARGIN,
    UNKNOWN
}

data class FreezingAltitudeFusion(
    val currentAltitudeMeters: Double?,
    val altitudeSourceEn: String,
    val altitudeSourcePt: String,
    val freezingLevelMeters: Double?,
    val snowLineMeters: Double?,
    val marginToFreezingMeters: Double?,
    val estimatedTempAtAltC: Double?,
    val altitudeToFreezeFraction: Float,
    val zone: FreezingZone
)

enum class BaroTrendState {
    STORM_LOW,
    FALLING_FRONT,
    RISING_CLEARING,
    HIGH_STABLE,
    STEADY,
    UNKNOWN
}

data class BaroStormFusion(
    val effectivePressureHpa: Double?,
    val isLiveHardwareBaro: Boolean,
    val deltaVsForecastHpa: Double?,
    val sessionDriftHpa: Double?,
    val trend: BaroTrendState,
    val gaugeFraction: Float
)

enum class RelativeWindSector {
    HEADWIND,
    TAILWIND,
    CROSSWIND_LEFT,
    CROSSWIND_RIGHT,
    CALM,
    UNKNOWN
}

data class HeadingWindFusion(
    val headingDeg: Int?,
    val headingCardinal: String,
    val windFromDeg: Int?,
    val windSpeedKmh: Double?,
    val signedRelativeDeg: Int?,
    val headwindComponentKmh: Double?,
    val crosswindComponentKmh: Double?,
    val sector: RelativeWindSector
)

enum class AmbientLightZone {
    PITCH_DARK,
    DIM_INDOOR,
    INDOOR_NORMAL,
    BRIGHT_INDOOR,
    OUTDOOR_SHADE,
    DIRECT_SUN,
    UNKNOWN
}

data class LuxSolarFusion(
    val ambientLux: Float?,
    val zone: AmbientLightZone,
    val likelyOutdoors: Boolean,
    val outdoorUvIndex: Double?,
    val outdoorSolarWm2: Double?,
    val logFraction: Float
)

data class AirDensityFusion(
    val airDensityKgM3: Double?,
    val densityAltitudeMeters: Double?,
    val speedOfSoundMs: Double?,
    val pressureHpaUsed: Double?,
    val isDenseAir: Boolean,
    val isThinAir: Boolean,
    val performanceFraction: Float
)

data class ThermalComfortFusion(
    val primaryTempC: Double?,
    val usesHardwareAmbientSensor: Boolean,
    val deltaIndoorOutdoorC: Double?,
    val batteryTempC: Float,
    val outdoorTempC: Double?,
    val feelsLikeC: Double?,
    val dewPointC: Double?,
    val comfortFraction: Float
)

data class LevelStatus(
    val pitchDeg: Float?,
    val rollDeg: Float?,
    val totalTiltDeg: Float?,
    val isLevel: Boolean,
    val levelAccuracyFraction: Float
)

enum class MagneticZone {
    LOW_SHIELDED,
    EARTH_NORMAL,
    ELEVATED_EMF,
    MAGNET_NEAR,
    UNKNOWN
}

data class MagneticFieldStatus(
    val microTesla: Float?,
    val zone: MagneticZone,
    val fraction: Float
)

enum class MotionLevel {
    STILL,
    LIGHT_MOTION,
    ACTIVE,
    HIGH_G,
    UNKNOWN
}

data class MotionGStatus(
    val gForce: Float?,
    val peakGForce: Float?,
    val linearMs2: Float?,
    val level: MotionLevel,
    val fraction: Float
)

object SensorFusionMath {
    private const val STANDARD_SEA_LEVEL_HPA = 1013.25
    private const val ISA_SEA_LEVEL_DENSITY = 1.225
    private const val ENVIRONMENTAL_LAPSE_RATE_C_PER_M = 0.0065

    fun computeBarometricAltitudeMeters(
        localPressureHpa: Double,
        seaLevelPressureHpa: Double = STANDARD_SEA_LEVEL_HPA
    ): Double {
        if (localPressureHpa <= 100.0 || seaLevelPressureHpa <= 100.0) return 0.0
        val ratio = (localPressureHpa / seaLevelPressureHpa).coerceIn(0.05, 1.35)
        return 44330.0 * (1.0 - ratio.pow(0.19029495))
    }

    fun resolveAltitudeMeters(
        sensor: DeviceSensorSnapshot,
        weather: WeatherSnapshot?
    ): Triple<Double?, String, String> {
        val localP = sensor.pressureHpa?.toDouble()
        val qnh = weather?.extendedMetrics?.pressureMslHpa
            ?: weather?.seaLevelPressureHpa?.toDouble()
            ?: weather?.pressureHpa?.toDouble()
            ?: STANDARD_SEA_LEVEL_HPA
        if (localP != null && localP in 300.0..1100.0) {
            val alt = computeBarometricAltitudeMeters(localP, qnh)
            val hasWeatherQnh = weather?.extendedMetrics?.pressureMslHpa != null || weather?.seaLevelPressureHpa != null
            return Triple(
                alt,
                if (hasWeatherQnh) "Baro (QNH)" else "Barometer",
                if (hasWeatherQnh) "Baro (QNH)" else "Barômetro"
            )
        }
        val gpsAlt = sensor.gpsAltitudeMeters
        if (gpsAlt != null && gpsAlt.isFinite() && gpsAlt in -500.0..9500.0) {
            return Triple(gpsAlt, "GPS Alt", "Alt. GPS")
        }
        val demAlt = weather?.extendedMetrics?.elevationMeters
        if (demAlt != null && demAlt.isFinite()) {
            return Triple(demAlt, "Terrain DEM", "Terreno DEM")
        }
        return Triple(null, "No sensor", "Sem sensor")
    }

    fun computeFreezingAltitudeFusion(
        currentAltitudeMeters: Double?,
        altitudeSourceEn: String,
        altitudeSourcePt: String,
        freezingLevelMeters: Double?,
        surfaceTempC: Double?
    ): FreezingAltitudeFusion {
        val snowLine = freezingLevelMeters?.let { (it - 300.0).coerceAtLeast(0.0) }
        val margin = if (currentAltitudeMeters != null && freezingLevelMeters != null) {
            freezingLevelMeters - currentAltitudeMeters
        } else {
            null
        }
        val estTemp = when {
            margin != null -> margin * ENVIRONMENTAL_LAPSE_RATE_C_PER_M
            surfaceTempC != null -> surfaceTempC
            else -> null
        }
        val zone = when {
            margin == null -> FreezingZone.UNKNOWN
            margin <= 0.0 -> FreezingZone.ABOVE_FREEZING
            margin <= 350.0 -> FreezingZone.FREEZE_ZONE
            margin <= 1000.0 -> FreezingZone.COLD_APPROACH
            else -> FreezingZone.SAFE_MARGIN
        }
        val fraction = when {
            currentAltitudeMeters != null && freezingLevelMeters != null && freezingLevelMeters > 50.0 ->
                (currentAltitudeMeters / freezingLevelMeters).toFloat().coerceIn(0f, 1f)
            currentAltitudeMeters != null ->
                ((currentAltitudeMeters.coerceAtLeast(0.0)) / 3500.0).toFloat().coerceIn(0f, 1f)
            else -> 0f
        }
        return FreezingAltitudeFusion(
            currentAltitudeMeters = currentAltitudeMeters,
            altitudeSourceEn = altitudeSourceEn,
            altitudeSourcePt = altitudeSourcePt,
            freezingLevelMeters = freezingLevelMeters,
            snowLineMeters = snowLine,
            marginToFreezingMeters = margin,
            estimatedTempAtAltC = estTemp,
            altitudeToFreezeFraction = fraction,
            zone = zone
        )
    }

    fun computePressureAnomalyFusion(
        localBaroHpa: Double?,
        weatherSurfaceHpa: Double?,
        weatherMslHpa: Double?,
        sessionBaselineHpa: Double?,
        capeJoulesPerKg: Double?
    ): BaroStormFusion {
        val isLive = localBaroHpa != null && localBaroHpa in 300.0..1100.0
        val effective = when {
            isLive -> localBaroHpa
            weatherSurfaceHpa != null -> weatherSurfaceHpa
            weatherMslHpa != null -> weatherMslHpa
            else -> null
        }
        val reference = weatherSurfaceHpa ?: weatherMslHpa
        val deltaForecast = if (isLive && reference != null) {
            localBaroHpa - reference
        } else {
            null
        }
        val sessionDrift = if (isLive && sessionBaselineHpa != null) {
            localBaroHpa - sessionBaselineHpa
        } else {
            null
        }
        val trend = when {
            effective == null -> BaroTrendState.UNKNOWN
            (capeJoulesPerKg != null && capeJoulesPerKg >= 1000.0) || effective < 1002.0 -> BaroTrendState.STORM_LOW
            (sessionDrift != null && sessionDrift <= -0.5) || (deltaForecast != null && deltaForecast <= -2.5) ->
                BaroTrendState.FALLING_FRONT
            (sessionDrift != null && sessionDrift >= 0.5) || (deltaForecast != null && deltaForecast >= 2.5) ->
                BaroTrendState.RISING_CLEARING
            effective >= 1020.0 -> BaroTrendState.HIGH_STABLE
            else -> BaroTrendState.STEADY
        }
        val gaugeFrac = effective?.let { ((it - 975.0) / 65.0).toFloat().coerceIn(0f, 1f) } ?: 0f
        return BaroStormFusion(
            effectivePressureHpa = effective,
            isLiveHardwareBaro = isLive,
            deltaVsForecastHpa = deltaForecast,
            sessionDriftHpa = sessionDrift,
            trend = trend,
            gaugeFraction = gaugeFrac
        )
    }

    fun normalizeSignedAngleDeg(deltaDeg: Int): Int {
        var d = ((deltaDeg + 180) % 360 + 360) % 360 - 180
        if (d == -180) d = 180
        return d
    }

    fun computeHeadingWindFusion(
        headingDeg: Int?,
        windFromDeg: Int?,
        windSpeedMs: Double?
    ): HeadingWindFusion {
        val normHeading = headingDeg?.let { ((it % 360) + 360) % 360 }
        val cardinal = normHeading?.let { formatWindCompass(it) } ?: "--"
        val windKmh = windSpeedMs?.let { (it * 3.6).coerceAtLeast(0.0) }
        if (normHeading == null || windFromDeg == null) {
            return HeadingWindFusion(
                headingDeg = normHeading,
                headingCardinal = cardinal,
                windFromDeg = windFromDeg,
                windSpeedKmh = windKmh,
                signedRelativeDeg = null,
                headwindComponentKmh = null,
                crosswindComponentKmh = null,
                sector = if (windKmh != null && windKmh < 3.0) RelativeWindSector.CALM else RelativeWindSector.UNKNOWN
            )
        }
        if (windKmh != null && windKmh < 3.0) {
            return HeadingWindFusion(
                headingDeg = normHeading,
                headingCardinal = cardinal,
                windFromDeg = windFromDeg,
                windSpeedKmh = windKmh,
                signedRelativeDeg = normalizeSignedAngleDeg(windFromDeg - normHeading),
                headwindComponentKmh = 0.0,
                crosswindComponentKmh = 0.0,
                sector = RelativeWindSector.CALM
            )
        }
        val relDeg = normalizeSignedAngleDeg(windFromDeg - normHeading)
        val relRad = relDeg * PI / 180.0
        val speed = windKmh ?: 0.0
        val headwind = speed * cos(relRad)
        val crosswind = speed * sin(relRad)
        val absRel = abs(relDeg)
        val sector = when {
            absRel <= 40 -> RelativeWindSector.HEADWIND
            absRel >= 140 -> RelativeWindSector.TAILWIND
            relDeg > 0 -> RelativeWindSector.CROSSWIND_RIGHT
            else -> RelativeWindSector.CROSSWIND_LEFT
        }
        return HeadingWindFusion(
            headingDeg = normHeading,
            headingCardinal = cardinal,
            windFromDeg = windFromDeg,
            windSpeedKmh = windKmh,
            signedRelativeDeg = relDeg,
            headwindComponentKmh = headwind,
            crosswindComponentKmh = crosswind,
            sector = sector
        )
    }

    fun computeLuxSolarFusion(
        ambientLux: Float?,
        solarWm2: Double?,
        uvIndex: Double?,
        isNight: Boolean
    ): LuxSolarFusion {
        val lux = ambientLux?.coerceAtLeast(0f)
        val zone = when {
            lux == null -> AmbientLightZone.UNKNOWN
            lux < 8f -> AmbientLightZone.PITCH_DARK
            lux < 80f -> AmbientLightZone.DIM_INDOOR
            lux < 450f -> AmbientLightZone.INDOOR_NORMAL
            lux < 2_000f -> AmbientLightZone.BRIGHT_INDOOR
            lux < 12_000f -> AmbientLightZone.OUTDOOR_SHADE
            else -> AmbientLightZone.DIRECT_SUN
        }
        val likelyOutdoors = !isNight && lux != null && lux >= 2_000f
        val logFrac = lux?.let { (log10(it.toDouble() + 1.0) / 5.0).toFloat().coerceIn(0f, 1f) } ?: 0f
        return LuxSolarFusion(
            ambientLux = lux,
            zone = zone,
            likelyOutdoors = likelyOutdoors,
            outdoorUvIndex = uvIndex,
            outdoorSolarWm2 = solarWm2,
            logFraction = logFrac
        )
    }

    fun computeAirDensityFusion(
        pressureHpa: Double?,
        tempCelsius: Double?,
        humidityPercent: Int?
    ): AirDensityFusion {
        if (pressureHpa == null || tempCelsius == null || pressureHpa !in 300.0..1100.0) {
            return AirDensityFusion(
                airDensityKgM3 = null,
                densityAltitudeMeters = null,
                speedOfSoundMs = null,
                pressureHpaUsed = pressureHpa,
                isDenseAir = false,
                isThinAir = false,
                performanceFraction = 0f
            )
        }
        val rh = (humidityPercent ?: 50).coerceIn(0, 100) / 100.0
        val tempK = tempCelsius + 273.15
        // Magnus-Tetens saturation vapor pressure (hPa)
        val esHpa = 6.1078 * 10.0.pow((7.5 * tempCelsius) / (tempCelsius + 237.3))
        val vaporHpa = (rh * esHpa).coerceIn(0.0, pressureHpa * 0.25)
        val dryHpa = (pressureHpa - vaporHpa).coerceAtLeast(100.0)
        // Moist air density in kg/m³
        val rho = (dryHpa * 100.0) / (287.058 * tempK) + (vaporHpa * 100.0) / (461.495 * tempK)
        // ISA density altitude in meters
        val densityAltM = 44330.77 * (1.0 - (rho / ISA_SEA_LEVEL_DENSITY).coerceIn(0.1, 1.6).pow(0.234969))
        val soundMs = 331.3 * sqrt((1.0 + tempCelsius / 273.15).coerceAtLeast(0.5))
        // Fraction maps 0.85..1.35 kg/m³ -> 0..1
        val frac = ((rho - 0.85) / 0.50).toFloat().coerceIn(0f, 1f)
        return AirDensityFusion(
            airDensityKgM3 = rho,
            densityAltitudeMeters = densityAltM,
            speedOfSoundMs = soundMs,
            pressureHpaUsed = pressureHpa,
            isDenseAir = rho >= 1.24,
            isThinAir = rho < 1.12,
            performanceFraction = frac
        )
    }

    fun computeThermalComfortFusion(
        ambientTempC: Float?,
        batteryTempC: Float,
        weatherTempC: Double?,
        feelsLikeC: Double?,
        dewPointC: Double?
    ): ThermalComfortFusion {
        val usesHw = ambientTempC != null && ambientTempC.isFinite() && ambientTempC in -40f..85f
        val primary = if (usesHw) ambientTempC.toDouble() else weatherTempC
        val delta = if (usesHw && weatherTempC != null) {
            ambientTempC.toDouble() - weatherTempC
        } else {
            null
        }
        val comfortFrac = primary?.let { ((it + 10.0) / 52.0).toFloat().coerceIn(0f, 1f) } ?: 0.5f
        return ThermalComfortFusion(
            primaryTempC = primary,
            usesHardwareAmbientSensor = usesHw,
            deltaIndoorOutdoorC = delta,
            batteryTempC = batteryTempC,
            outdoorTempC = weatherTempC,
            feelsLikeC = feelsLikeC,
            dewPointC = dewPointC,
            comfortFraction = comfortFrac
        )
    }

    fun computeLevelStatus(pitchDeg: Float?, rollDeg: Float?): LevelStatus {
        if (pitchDeg == null || rollDeg == null) {
            return LevelStatus(null, null, null, isLevel = false, levelAccuracyFraction = 0f)
        }
        val tilt = hypot(pitchDeg.toDouble(), rollDeg.toDouble()).toFloat()
        val isLevel = tilt < 1.5f
        // 1.0 when perfectly level (0°), tapering to 0.0 at >= 35°
        val accuracy = (1f - (tilt / 35f)).coerceIn(0f, 1f)
        return LevelStatus(
            pitchDeg = pitchDeg,
            rollDeg = rollDeg,
            totalTiltDeg = tilt,
            isLevel = isLevel,
            levelAccuracyFraction = accuracy
        )
    }

    fun classifyMagneticFieldUt(ut: Float?): MagneticFieldStatus {
        if (ut == null || !ut.isFinite()) {
            return MagneticFieldStatus(null, MagneticZone.UNKNOWN, 0f)
        }
        val clean = ut.coerceAtLeast(0f)
        val zone = when {
            clean < 20f -> MagneticZone.LOW_SHIELDED
            clean <= 68f -> MagneticZone.EARTH_NORMAL
            clean <= 125f -> MagneticZone.ELEVATED_EMF
            else -> MagneticZone.MAGNET_NEAR
        }
        val frac = (clean / 150f).coerceIn(0f, 1f)
        return MagneticFieldStatus(clean, zone, frac)
    }

    fun classifyMotionGForce(gForce: Float?, peakGForce: Float?, linearMs2: Float?): MotionGStatus {
        if (gForce == null || !gForce.isFinite()) {
            return MotionGStatus(null, peakGForce, linearMs2, MotionLevel.UNKNOWN, 0f)
        }
        val lin = (linearMs2 ?: abs(gForce - 1f) * 9.80665f).coerceAtLeast(0f)
        val deltaG = abs(gForce - 1f)
        val level = when {
            deltaG < 0.08f && lin < 0.55f -> MotionLevel.STILL
            gForce < 1.35f && lin < 2.6f -> MotionLevel.LIGHT_MOTION
            gForce < 1.85f && lin < 6.5f -> MotionLevel.ACTIVE
            else -> MotionLevel.HIGH_G
        }
        val frac = ((gForce - 0.5f) / 2.2f).coerceIn(0f, 1f)
        return MotionGStatus(gForce, peakGForce, lin, level, frac)
    }

    fun formatCompactLux(lux: Float): String = when {
        lux >= 10_000f -> "${"%.1f".format(lux / 1000f)}k lx"
        lux >= 1_000f -> "${"%.1f".format(lux / 1000f)}k lx"
        lux >= 10f -> "${lux.roundToInt()} lx"
        else -> "${"%.1f".format(lux)} lx"
    }
}

private fun readLastKnownGpsAltitude(context: Context): Double? {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    return try {
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
        providers.firstNotNullOfOrNull { provider ->
            runCatching {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && loc.hasAltitude()) loc.altitude else null
            }.getOrNull()
        }
    } catch (_: SecurityException) {
        null
    }
}

@Composable
fun rememberLiveDeviceSensors(
    context: Context,
    needs: Set<SensorNeed>
): DeviceSensorSnapshot {
    if (needs.isEmpty()) return DeviceSensorSnapshot.EMPTY

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    val initialSnapshot = remember(context, sensorManager, needs) {
        DeviceSensorSnapshot(
            hasBarometer = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE) != null,
            gpsAltitudeMeters = if (SensorNeed.BAROMETER in needs) readLastKnownGpsAltitude(context) else null,
            hasLightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT) != null,
            hasOrientationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
                sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) != null ||
                (sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                    sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null),
            hasMagnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null,
            hasAccelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
            hasAmbientTempSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE) != null,
            hasAmbientHumiditySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_RELATIVE_HUMIDITY) != null
        )
    }

    var snapshot by remember(initialSnapshot) { mutableStateOf(initialSnapshot) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(sensorManager, needs, lifecycleOwner) {
        if (sensorManager == null) {
            onDispose {}
        } else {
            val registered = mutableListOf<Sensor>()
            var lastEmitMs = 0L

            var pressureHpa: Float? = null
            var baselinePressureHpa: Float? = null
            var ambientLux: Float? = null
            var azimuthDeg: Int? = null
            var smoothAzimuthRadSin = 0.0
            var smoothAzimuthRadCos = 1.0
            var azimuthInitialized = false
            var pitchDeg: Float? = null
            var rollDeg: Float? = null
            var magneticFieldUt: Float? = null
            var gForce: Float? = null
            var peakGForce: Float? = null
            var linearAccelMs2: Float? = null
            var ambientTempC: Float? = null
            var ambientHumidityPct: Float? = null

            val rotationMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)
            val lastAccel = FloatArray(3)
            val lastMag = FloatArray(3)
            var hasAccelSample = false
            var hasMagSample = false

            fun publishIfDue(force: Boolean = false) {
                val now = SystemClock.elapsedRealtime()
                if (!force && now - lastEmitMs < 150L) return
                lastEmitMs = now
                snapshot = snapshot.copy(
                    pressureHpa = pressureHpa,
                    sessionBaselinePressureHpa = baselinePressureHpa,
                    ambientLux = ambientLux,
                    azimuthDeg = azimuthDeg,
                    pitchDeg = pitchDeg,
                    rollDeg = rollDeg,
                    magneticFieldUt = magneticFieldUt,
                    gForce = gForce,
                    peakGForce = peakGForce,
                    linearAccelMs2 = linearAccelMs2,
                    ambientTempCelsius = ambientTempC,
                    ambientHumidityPercent = ambientHumidityPct
                )
            }

            fun updateOrientationFromMatrix(rotMat: FloatArray) {
                SensorManager.getOrientation(rotMat, orientationAngles)
                val rawAzRad = orientationAngles[0].toDouble()
                val rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                val rawRoll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

                // Exponential circular smoothing for jitter-free compass heading
                if (!azimuthInitialized) {
                    smoothAzimuthRadSin = sin(rawAzRad)
                    smoothAzimuthRadCos = cos(rawAzRad)
                    azimuthInitialized = true
                } else {
                    val alpha = 0.28
                    smoothAzimuthRadSin = smoothAzimuthRadSin * (1.0 - alpha) + sin(rawAzRad) * alpha
                    smoothAzimuthRadCos = smoothAzimuthRadCos * (1.0 - alpha) + cos(rawAzRad) * alpha
                }
                val azDeg = ((Math.toDegrees(atan2(smoothAzimuthRadSin, smoothAzimuthRadCos)).roundToInt() % 360) + 360) % 360
                azimuthDeg = azDeg
                pitchDeg = pitchDeg?.let { it * 0.65f + rawPitch * 0.35f } ?: rawPitch
                rollDeg = rollDeg?.let { it * 0.65f + rawRoll * 0.35f } ?: rawRoll
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val v = event.values
                    if (v.isEmpty()) return
                    var firstRead = false
                    when (event.sensor.type) {
                        Sensor.TYPE_PRESSURE -> {
                            val p = v[0]
                            if (p.isFinite() && p in 300f..1100f) {
                                firstRead = pressureHpa == null
                                pressureHpa = pressureHpa?.let { it * 0.75f + p * 0.25f } ?: p
                                if (baselinePressureHpa == null) baselinePressureHpa = p
                            }
                        }

                        Sensor.TYPE_LIGHT -> {
                            val lx = v[0]
                            if (lx.isFinite() && lx >= 0f) {
                                firstRead = ambientLux == null
                                ambientLux = lx
                            }
                        }

                        Sensor.TYPE_ROTATION_VECTOR,
                        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                            firstRead = azimuthDeg == null
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, v)
                            updateOrientationFromMatrix(rotationMatrix)
                        }

                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            if (v.size >= 3) {
                                val mag = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                                if (mag.isFinite()) {
                                    firstRead = magneticFieldUt == null
                                    magneticFieldUt = magneticFieldUt?.let { it * 0.7f + mag * 0.3f } ?: mag
                                }
                                System.arraycopy(v, 0, lastMag, 0, 3)
                                hasMagSample = true
                                if (SensorNeed.ORIENTATION in needs &&
                                    sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) == null &&
                                    sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) == null &&
                                    hasAccelSample
                                ) {
                                    if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) {
                                        updateOrientationFromMatrix(rotationMatrix)
                                    }
                                }
                            }
                        }

                        Sensor.TYPE_ACCELEROMETER -> {
                            if (v.size >= 3) {
                                val accelMag = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                                val g = accelMag / SensorManager.STANDARD_GRAVITY
                                if (g.isFinite()) {
                                    firstRead = gForce == null
                                    gForce = gForce?.let { it * 0.55f + g * 0.45f } ?: g
                                    peakGForce = maxOf(peakGForce ?: g, g)
                                }
                                System.arraycopy(v, 0, lastAccel, 0, 3)
                                hasAccelSample = true
                                if (SensorNeed.ORIENTATION in needs &&
                                    sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) == null &&
                                    sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) == null &&
                                    hasMagSample
                                ) {
                                    if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) {
                                        updateOrientationFromMatrix(rotationMatrix)
                                    }
                                }
                            }
                        }

                        Sensor.TYPE_LINEAR_ACCELERATION -> {
                            if (v.size >= 3) {
                                val lin = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                                if (lin.isFinite()) {
                                    linearAccelMs2 = linearAccelMs2?.let { it * 0.6f + lin * 0.4f } ?: lin
                                }
                            }
                        }

                        Sensor.TYPE_AMBIENT_TEMPERATURE -> {
                            if (v[0].isFinite()) {
                                firstRead = ambientTempC == null
                                ambientTempC = v[0]
                            }
                        }

                        Sensor.TYPE_RELATIVE_HUMIDITY -> {
                            if (v[0].isFinite()) {
                                firstRead = ambientHumidityPct == null
                                ambientHumidityPct = v[0]
                            }
                        }
                    }
                    publishIfDue(force = firstRead)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun samplingPeriodFor(type: Int): Int = when (type) {
                Sensor.TYPE_PRESSURE,
                Sensor.TYPE_LIGHT,
                Sensor.TYPE_AMBIENT_TEMPERATURE,
                Sensor.TYPE_RELATIVE_HUMIDITY -> SensorManager.SENSOR_DELAY_NORMAL
                else -> SensorManager.SENSOR_DELAY_UI
            }

            var isRegistered = false

            fun registerAll() {
                if (isRegistered) return
                registered.clear()
                fun registerIfPresent(type: Int) {
                    val s = sensorManager.getDefaultSensor(type) ?: return
                    if (registered.none { it.type == type }) {
                        sensorManager.registerListener(listener, s, samplingPeriodFor(type))
                        registered.add(s)
                    }
                }

                if (SensorNeed.BAROMETER in needs) registerIfPresent(Sensor.TYPE_PRESSURE)
                if (SensorNeed.LIGHT in needs) registerIfPresent(Sensor.TYPE_LIGHT)
                if (SensorNeed.ORIENTATION in needs) {
                    val rot = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                        ?: sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
                    if (rot != null) {
                        registerIfPresent(rot.type)
                    } else {
                        registerIfPresent(Sensor.TYPE_ACCELEROMETER)
                        registerIfPresent(Sensor.TYPE_MAGNETIC_FIELD)
                    }
                }
                if (SensorNeed.MAGNETOMETER in needs) registerIfPresent(Sensor.TYPE_MAGNETIC_FIELD)
                if (SensorNeed.MOTION in needs) {
                    registerIfPresent(Sensor.TYPE_ACCELEROMETER)
                    registerIfPresent(Sensor.TYPE_LINEAR_ACCELERATION)
                }
                if (SensorNeed.AMBIENT_CLIMATE in needs) {
                    registerIfPresent(Sensor.TYPE_AMBIENT_TEMPERATURE)
                    registerIfPresent(Sensor.TYPE_RELATIVE_HUMIDITY)
                }
                isRegistered = registered.isNotEmpty()
            }

            fun unregisterAll() {
                if (isRegistered) {
                    sensorManager.unregisterListener(listener)
                    isRegistered = false
                }
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> registerAll()
                    Lifecycle.Event.ON_PAUSE -> unregisterAll()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                registerAll()
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                unregisterAll()
            }
        }
    }

    return snapshot
}
