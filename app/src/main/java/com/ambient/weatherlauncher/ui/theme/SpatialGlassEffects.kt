package com.ambient.weatherlauncher.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Normalized device tilt in the range [-1f, 1f] along the X (roll / left-right)
 * and Y (pitch / forward-back) axes for spatial parallax and specular glass rims.
 */
@Immutable
data class DeviceTiltState(
    val tiltX: Float = 0f,
    val tiltY: Float = 0f
)

val LocalDeviceTilt = compositionLocalOf { DeviceTiltState() }

/**
 * State-backed tilt provider so consumers that read `.value` inside `graphicsLayer` or draw
 * scopes update purely on the GPU render thread without recomposing parent composables.
 */
val LocalDeviceTiltState = compositionLocalOf<State<DeviceTiltState>> {
    mutableStateOf(DeviceTiltState())
}

/**
 * Broadcasts whether ambient launcher visual effects (raindrops, parallax, particles) should
 * actively animate (false when paused, covered by a full-screen overlay, or in Power Saver).
 */
val LocalLauncherEffectsActive = compositionLocalOf { true }

private const val TILT_DEADZONE = 0.008f
private const val TILT_EMIT_EPSILON = 0.008f
private const val FULL_TILT_RADIANS = (20.0 * PI / 180.0).toFloat()
private const val SENSOR_EMIT_MIN_INTERVAL_MS = 45L
private const val RAINDROP_NORMAL_FRAME_NANOS = 42_000_000L // ~24fps (smooth water beads, 1/5th GPU cost vs 120Hz)
private const val RAINDROP_POWER_SAVE_FRAME_NANOS = 84_000_000L // ~12fps

fun shouldRunTiltSensor(enabled: Boolean, isPowerSaveMode: Boolean): Boolean =
    enabled && !isPowerSaveMode

fun computeRaindropFrameIntervalNanos(isPowerSaveMode: Boolean): Long =
    if (isPowerSaveMode) RAINDROP_POWER_SAVE_FRAME_NANOS else RAINDROP_NORMAL_FRAME_NANOS

/**
 * Maps Android display rotation (`Surface.ROTATION_*`) to [SensorManager.remapCoordinateSystem]
 * axes so horizontal/vertical spatial parallax matches the screen orientation on landscape tablets
 * as well as portrait phones.
 */
fun resolveDisplayRemapAxes(displayRotation: Int): Pair<Int, Int> = when (displayRotation) {
    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
}

/**
 * Rotates raw accelerometer X/Y gravity components into the active screen coordinate frame.
 */
fun remapAccelerometerToDisplay(
    rawGx: Float,
    rawGy: Float,
    displayRotation: Int
): Pair<Float, Float> = when (displayRotation) {
    Surface.ROTATION_90 -> -rawGy to rawGx
    Surface.ROTATION_180 -> -rawGx to -rawGy
    Surface.ROTATION_270 -> rawGy to -rawGx
    else -> rawGx to rawGy
}

/**
 * Computes shortest-arc angular delta from a resting baseline and normalizes to [-1f, 1f],
 * preventing saturation when a tablet rests in a folio stand or angled dock.
 */
fun computeBaselineRelativeTilt(
    angleRad: Float,
    baselineRad: Float,
    fullTiltRad: Float = FULL_TILT_RADIANS
): Float {
    if (!angleRad.isFinite() || !baselineRad.isFinite() || !fullTiltRad.isFinite() || fullTiltRad <= 0f) {
        return 0f
    }
    val delta = atan2(
        sin((angleRad - baselineRad).toDouble()),
        cos((angleRad - baselineRad).toDouble())
    ).toFloat()
    return (delta / fullTiltRad).coerceIn(-1f, 1f)
}

private fun readDisplayRotation(context: Context): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull()?.let { return it }
    }
    @Suppress("DEPRECATION")
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    @Suppress("DEPRECATION")
    return runCatching { wm?.defaultDisplay?.rotation }.getOrNull() ?: Surface.ROTATION_0
}

/**
 * Exponential low-pass filter with [-1f, 1f] clamping and a small deadzone to suppress
 * micro-jitter from MEMS sensors while preserving responsive tilt feel.
 */
fun lowPassTiltFilter(
    prev: DeviceTiltState,
    rawX: Float,
    rawY: Float,
    alpha: Float = 0.14f
): DeviceTiltState {
    val safeAlpha = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 0.14f
    val clampedPrevX = if (prev.tiltX.isFinite()) prev.tiltX.coerceIn(-1f, 1f) else 0f
    val clampedPrevY = if (prev.tiltY.isFinite()) prev.tiltY.coerceIn(-1f, 1f) else 0f
    val targetX = if (rawX.isFinite()) rawX.coerceIn(-1f, 1f) else clampedPrevX
    val targetY = if (rawY.isFinite()) rawY.coerceIn(-1f, 1f) else clampedPrevY

    val nextX = filterAxis(clampedPrevX, targetX, safeAlpha)
    val nextY = filterAxis(clampedPrevY, targetY, safeAlpha)
    return DeviceTiltState(tiltX = nextX, tiltY = nextY)
}

private fun filterAxis(prev: Float, target: Float, alpha: Float): Float {
    val delta = target - prev
    if (abs(delta) < TILT_DEADZONE) {
        return if (abs(target) < TILT_DEADZONE && abs(prev) < TILT_DEADZONE) 0f else prev
    }
    val smoothed = (prev + alpha * delta).coerceIn(-1f, 1f)
    return if (abs(smoothed) < TILT_DEADZONE * 0.5f && abs(target) < TILT_DEADZONE) {
        0f
    } else {
        smoothed
    }
}

/**
 * Tracks smoothed device tilt using [Sensor.TYPE_GAME_ROTATION_VECTOR] (with fallback to
 * [Sensor.TYPE_ACCELEROMETER]) at low-power [SensorManager.SENSOR_DELAY_UI].
 * Returns a [State] holder so callers can read `.value` inside draw/graphicsLayer phases
 * without triggering full-tree Compose recompositions. Automatically pauses on `ON_PAUSE`,
 * when disabled, or when Android Power Saver is active.
 */
@Composable
fun rememberDeviceTiltStateHolder(enabled: Boolean = true): State<DeviceTiltState> {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    val displayRotation = remember(context, configuration.orientation) {
        readDisplayRotation(context)
    }

    val tiltState = remember { mutableStateOf(DeviceTiltState()) }

    DisposableEffect(enabled, sensorManager, powerManager, lifecycleOwner, displayRotation) {
        if (!enabled || sensorManager == null) {
            tiltState.value = DeviceTiltState()
            return@DisposableEffect onDispose {}
        }

        val gameRotation = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        val accelerometer = if (gameRotation == null) {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } else {
            null
        }
        val activeSensor = gameRotation ?: accelerometer
        if (activeSensor == null) {
            return@DisposableEffect onDispose {}
        }

        val rawRotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val (remapAxisX, remapAxisY) = resolveDisplayRemapAxes(displayRotation)
        var currentFiltered = DeviceTiltState()
        tiltState.value = currentFiltered
        var baselinePitchRad: Float? = null
        var baselineRollRad: Float? = null
        var baselineAccelX: Float? = null
        var baselineAccelY: Float? = null
        var lastEmitMs = 0L
        var isRegistered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val values = event.values
                if (values.size < 3) return

                val nowMs = SystemClock.elapsedRealtime()
                if (nowMs - lastEmitMs < SENSOR_EMIT_MIN_INTERVAL_MS) return

                val rawX: Float
                val rawY: Float
                when (event.sensor.type) {
                    Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rawRotationMatrix, values)
                        if (remapAxisX == SensorManager.AXIS_X && remapAxisY == SensorManager.AXIS_Y) {
                            System.arraycopy(rawRotationMatrix, 0, remappedMatrix, 0, 9)
                        } else {
                            SensorManager.remapCoordinateSystem(
                                rawRotationMatrix,
                                remapAxisX,
                                remapAxisY,
                                remappedMatrix
                            )
                        }
                        SensorManager.getOrientation(remappedMatrix, orientationAngles)
                        val pitchRad = orientationAngles[1]
                        val rollRad = orientationAngles[2]
                        if (!pitchRad.isFinite() || !rollRad.isFinite()) return

                        val refPitch = baselinePitchRad ?: pitchRad.also { baselinePitchRad = it }
                        val refRoll = baselineRollRad ?: rollRad.also { baselineRollRad = it }
                        val deltaPitch = atan2(
                            sin((pitchRad - refPitch).toDouble()),
                            cos((pitchRad - refPitch).toDouble())
                        ).toFloat()
                        val deltaRoll = atan2(
                            sin((rollRad - refRoll).toDouble()),
                            cos((rollRad - refRoll).toDouble())
                        ).toFloat()
                        baselinePitchRad = refPitch + deltaPitch * 0.006f
                        baselineRollRad = refRoll + deltaRoll * 0.006f
                        rawX = computeBaselineRelativeTilt(rollRad, refRoll, FULL_TILT_RADIANS)
                        rawY = computeBaselineRelativeTilt(pitchRad, refPitch, FULL_TILT_RADIANS)
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        val rawGx = values[0] / SensorManager.STANDARD_GRAVITY
                        val rawGy = values[1] / SensorManager.STANDARD_GRAVITY
                        if (!rawGx.isFinite() || !rawGy.isFinite()) return
                        val (gx, gy) = remapAccelerometerToDisplay(rawGx, rawGy, displayRotation)

                        val refGx = baselineAccelX ?: gx.coerceIn(-0.95f, 0.95f).also {
                            baselineAccelX = it
                        }
                        val refGy = baselineAccelY ?: gy.coerceIn(-0.95f, 0.95f).also {
                            baselineAccelY = it
                        }
                        baselineAccelX = refGx + (gx - refGx) * 0.006f
                        baselineAccelY = refGy + (gy - refGy) * 0.006f
                        rawX = (-(gx - refGx) / 0.36f).coerceIn(-1f, 1f)
                        rawY = ((gy - refGy) / 0.36f).coerceIn(-1f, 1f)
                    }

                    else -> return
                }

                lastEmitMs = nowMs
                val next = lowPassTiltFilter(currentFiltered, rawX, rawY)
                if (abs(next.tiltX - currentFiltered.tiltX) >= TILT_EMIT_EPSILON ||
                    abs(next.tiltY - currentFiltered.tiltY) >= TILT_EMIT_EPSILON ||
                    (next.tiltX == 0f && currentFiltered.tiltX != 0f) ||
                    (next.tiltY == 0f && currentFiltered.tiltY != 0f)
                ) {
                    currentFiltered = next
                    tiltState.value = next
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun registerSensor() {
            val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
            if (!shouldRunTiltSensor(enabled, isPowerSave)) {
                if (tiltState.value != DeviceTiltState()) {
                    tiltState.value = DeviceTiltState()
                }
                return
            }
            if (!isRegistered) {
                isRegistered = sensorManager.registerListener(
                    listener,
                    activeSensor,
                    SensorManager.SENSOR_DELAY_UI
                )
            }
        }

        fun unregisterSensor() {
            if (isRegistered) {
                sensorManager.unregisterListener(listener)
                isRegistered = false
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerSensor()
                Lifecycle.Event.ON_PAUSE -> unregisterSensor()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerSensor()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            unregisterSensor()
        }
    }

    return tiltState
}

@Composable
fun rememberDeviceTiltState(enabled: Boolean = true): DeviceTiltState {
    return rememberDeviceTiltStateHolder(enabled = enabled).value
}

/**
 * Returns true for OpenWeatherMap thunderstorm (200..232), drizzle (300..321),
 * and rain (500..531) condition IDs.
 */
fun isRainWeatherCondition(weatherId: Int): Boolean = weatherId in 200..599

/**
 * Maps an OpenWeatherMap [weatherId] and hourly rainfall rate ([rain1hMm]) to a
 * normalized [0f, 1f] visual intensity for glass droplet beading and animations.
 */
fun computeRainIntensity(weatherId: Int, rain1hMm: Double): Float {
    if (!isRainWeatherCondition(weatherId)) return 0f

    val baseIntensity = when (weatherId) {
        // Drizzle
        300, 310 -> 0.25f
        301, 311 -> 0.34f
        in 302..321 -> 0.44f
        // Rain
        500, 520 -> 0.38f
        501, 521 -> 0.58f
        511 -> 0.64f
        502, 522 -> 0.78f
        503, 504, 531 -> 0.92f
        in 500..599 -> 0.52f
        // Thunderstorm
        200, 210, 230 -> 0.62f
        201, 211, 231 -> 0.78f
        202, 212, 221, 232 -> 0.95f
        else -> 0.72f
    }

    val safeRainMm = if (rain1hMm.isFinite() && rain1hMm > 0.0) rain1hMm else 0.0
    val rateFactor = (safeRainMm / 10.0).toFloat().coerceIn(0f, 1f)
    return (baseIntensity + (1f - baseIntensity) * rateFactor * 0.65f).coerceIn(0f, 1f)
}

/**
 * Renders subtle, refractive rainwater beads along the top glass rim and occasional slow-sliding
 * droplets with specular catch-light highlights when [isRaining] is true.
 *
 * Zero-cost when `!isRaining` (returns `this` immediately without attaching any node or frame loop)
 * and zero heap allocation inside the per-frame draw pass.
 */
fun Modifier.weatherGlassRaindrops(
    isRaining: Boolean,
    rainIntensity: Float,
    cornerRadiusDp: Float = 22f,
    isAnimating: Boolean = true
): Modifier {
    val clampedIntensity = if (rainIntensity.isFinite()) rainIntensity.coerceIn(0f, 1f) else 0f
    if (!isRaining || clampedIntensity <= 0.01f) return this
    return this then WeatherGlassRaindropsElement(
        rainIntensity = clampedIntensity,
        cornerRadiusDp = cornerRadiusDp.coerceAtLeast(0f),
        isAnimating = isAnimating
    )
}

private data class WeatherGlassRaindropsElement(
    val rainIntensity: Float,
    val cornerRadiusDp: Float,
    val isAnimating: Boolean
) : ModifierNodeElement<WeatherGlassRaindropsNode>() {
    override fun create(): WeatherGlassRaindropsNode =
        WeatherGlassRaindropsNode(rainIntensity, cornerRadiusDp, isAnimating)

    override fun update(node: WeatherGlassRaindropsNode) {
        node.rainIntensity = rainIntensity
        node.cornerRadiusDp = cornerRadiusDp
        node.updateAnimating(isAnimating)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "weatherGlassRaindrops"
        properties["rainIntensity"] = rainIntensity
        properties["cornerRadiusDp"] = cornerRadiusDp
        properties["isAnimating"] = isAnimating
    }
}

private class RimBead(
    val xFrac: Float,
    val yOffsetDp: Float,
    val radiusDp: Float,
    val shimmerPhase: Float,
    val shimmerSpeed: Float,
    val threshold: Float
)

private class SlidingBead(
    var xFrac: Float,
    var yFrac: Float,
    var speedPerSec: Float,
    var radiusDp: Float,
    var waitSec: Float,
    var trailFrac: Float,
    val wobblePhase: Float,
    val threshold: Float
)

private class WeatherGlassRaindropsNode(
    var rainIntensity: Float,
    var cornerRadiusDp: Float,
    private var isAnimating: Boolean
) : Modifier.Node(), DrawModifierNode {

    private var elapsedSec: Float = 0f
    private var animationJob: Job? = null

    // Pre-allocated deterministic top-rim refractive water beads (zero draw-loop allocation)
    private val rimBeads: Array<RimBead> = arrayOf(
        RimBead(0.11f, 2.2f, 2.1f, 0.3f, 0.9f, 0.05f),
        RimBead(0.19f, 3.0f, 1.5f, 1.4f, 1.1f, 0.20f),
        RimBead(0.27f, 2.0f, 2.4f, 2.2f, 0.8f, 0.05f),
        RimBead(0.35f, 3.4f, 1.4f, 3.1f, 1.3f, 0.35f),
        RimBead(0.43f, 2.3f, 1.9f, 0.8f, 1.0f, 0.15f),
        RimBead(0.51f, 2.8f, 2.5f, 4.0f, 0.75f, 0.05f),
        RimBead(0.58f, 2.1f, 1.6f, 2.6f, 1.2f, 0.40f),
        RimBead(0.66f, 3.2f, 2.2f, 5.1f, 0.85f, 0.10f),
        RimBead(0.73f, 2.4f, 1.5f, 1.9f, 1.15f, 0.50f),
        RimBead(0.81f, 2.6f, 2.3f, 3.7f, 0.95f, 0.08f),
        RimBead(0.89f, 2.9f, 1.7f, 0.5f, 1.05f, 0.25f),
        RimBead(0.23f, 4.2f, 1.3f, 4.8f, 1.25f, 0.60f),
        RimBead(0.62f, 4.4f, 1.4f, 2.9f, 1.1f, 0.65f),
        RimBead(0.77f, 4.1f, 1.5f, 5.7f, 0.9f, 0.72f)
    )

    // Pre-allocated slow sliding glass beads with surface-tension hesitation
    private val slidingBeads: Array<SlidingBead> = arrayOf(
        SlidingBead(0.22f, 0.05f, 0.095f, 2.2f, 0.4f, 0.06f, 0.5f, 0.15f),
        SlidingBead(0.49f, 0.02f, 0.082f, 2.5f, 2.1f, 0.07f, 1.7f, 0.28f),
        SlidingBead(0.76f, 0.04f, 0.105f, 2.0f, 1.2f, 0.055f, 2.9f, 0.18f),
        SlidingBead(0.37f, 0.03f, 0.088f, 1.9f, 3.4f, 0.05f, 4.1f, 0.55f),
        SlidingBead(0.64f, 0.03f, 0.115f, 2.3f, 2.8f, 0.065f, 5.2f, 0.70f)
    )

    override fun onAttach() {
        if (isAnimating) {
            startAnimationLoop()
        }
    }

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
    }

    fun updateAnimating(active: Boolean) {
        if (isAnimating == active) return
        isAnimating = active
        if (!isAttached) return
        if (active) {
            startAnimationLoop()
        } else {
            animationJob?.cancel()
            animationJob = null
        }
    }

    private fun startAnimationLoop() {
        if (animationJob?.isActive == true) return
        animationJob = coroutineScope.launch {
            var lastDrawNanos = 0L
            while (isActive && isAnimating) {
                withFrameNanos { nanos ->
                    if (lastDrawNanos == 0L) {
                        lastDrawNanos = nanos
                    } else {
                        val deltaNanos = nanos - lastDrawNanos
                        if (deltaNanos >= RAINDROP_NORMAL_FRAME_NANOS) {
                            val dt = (deltaNanos / 1_000_000_000f).coerceIn(0f, 0.12f)
                            step(dt)
                            lastDrawNanos = nanos
                            invalidateDraw()
                        }
                    }
                }
            }
        }
    }

    private fun step(dt: Float) {
        elapsedSec += dt
        val intensity = rainIntensity.coerceIn(0f, 1f)
        val speedScale = 0.65f + intensity * 0.85f
        for (i in slidingBeads.indices) {
            val bead = slidingBeads[i]
            if (intensity < bead.threshold) continue
            if (bead.waitSec > 0f) {
                bead.waitSec -= dt
                continue
            }
            // Gentle surface-tension modulation: slight pause-and-glide cadence
            val glidePulse = 0.45f + 0.55f * (0.5f + 0.5f * sin(elapsedSec * 2.4f + bead.wobblePhase))
            bead.yFrac += bead.speedPerSec * speedScale * glidePulse * dt
            if (bead.yFrac > 0.92f) {
                bead.yFrac = 0.03f
                // Deterministic pseudo-random X shift across the top rim without Random allocations
                val shifted = (bead.xFrac + 0.29f + (i * 0.07f)) % 0.74f
                bead.xFrac = 0.13f + shifted
                bead.waitSec = (1.4f + (i % 3) * 1.1f) / (0.6f + intensity)
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val intensity = rainIntensity.coerceIn(0f, 1f)
        if (intensity <= 0.01f || size.width < 24f || size.height < 24f) return

        val cornerInsetPx = (cornerRadiusDp * density * 0.55f).coerceAtMost(size.width * 0.22f)
        val usableWidth = (size.width - cornerInsetPx * 2f).coerceAtLeast(1f)
        val topRimBaseAlpha = (0.28f + intensity * 0.28f).coerceAtMost(0.58f)

        // 1. Subtle refractive beads clinging along the top glass rim
        for (i in rimBeads.indices) {
            val bead = rimBeads[i]
            if (intensity < bead.threshold) continue
            val cx = cornerInsetPx + bead.xFrac * usableWidth
            val cy = (bead.yOffsetDp * density).coerceIn(2f, size.height * 0.18f)
            val rx = bead.radiusDp * density * (0.95f + intensity * 0.15f)
            val ry = rx * 0.78f
            val shimmer = 0.84f + 0.16f * sin(elapsedSec * bead.shimmerSpeed + bead.shimmerPhase)
            val bodyAlpha = topRimBaseAlpha * shimmer

            // Soft underside refraction shadow
            drawOval(
                color = Color.Black.copy(alpha = bodyAlpha * 0.42f),
                topLeft = Offset(cx - rx, cy - ry + 0.8f * density),
                size = Size(rx * 2f, ry * 2f)
            )
            // Translucent glass droplet body
            drawOval(
                color = DropletGlassTint.copy(alpha = bodyAlpha * 0.55f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            // Crisp specular catch-light dot on upper-left curvature
            drawCircle(
                color = Color.White.copy(alpha = (bodyAlpha * 1.35f).coerceAtMost(0.82f)),
                radius = (rx * 0.34f).coerceAtLeast(0.8f),
                center = Offset(cx - rx * 0.30f, cy - ry * 0.28f)
            )
        }

        // 2. Occasional slow-sliding glass beads with faint moisture trail
        for (i in slidingBeads.indices) {
            val bead = slidingBeads[i]
            if (intensity < bead.threshold || bead.waitSec > 0f) continue

            val fadeIn = ((bead.yFrac - 0.03f) / 0.09f).coerceIn(0f, 1f)
            val fadeOut = ((0.92f - bead.yFrac) / 0.18f).coerceIn(0f, 1f)
            val visibility = fadeIn * fadeOut
            if (visibility <= 0.02f) continue

            val wobblePx = sin(bead.yFrac * 18f + bead.wobblePhase) * 1.6f * density
            val cx = (cornerInsetPx + bead.xFrac * usableWidth + wobblePx)
                .coerceIn(cornerInsetPx, size.width - cornerInsetPx)
            val cy = bead.yFrac * size.height
            val rx = bead.radiusDp * density * 0.88f
            val ry = rx * 1.24f
            val alpha = (0.34f + intensity * 0.30f) * visibility

            // Faint moisture trail behind sliding droplet
            val trailTopY = (cy - bead.trailFrac * size.height).coerceAtLeast(cornerInsetPx * 0.35f)
            if (cy - trailTopY > 2f) {
                drawLine(
                    color = DropletGlassTint.copy(alpha = alpha * 0.24f),
                    start = Offset(cx, trailTopY),
                    end = Offset(cx, cy - ry * 0.7f),
                    strokeWidth = (rx * 0.45f).coerceAtLeast(0.75f),
                    cap = StrokeCap.Round
                )
            }

            // Underside refraction shadow
            drawOval(
                color = Color.Black.copy(alpha = alpha * 0.38f),
                topLeft = Offset(cx - rx, cy - ry + 0.9f * density),
                size = Size(rx * 2f, ry * 2f)
            )
            // Teardrop glass body
            drawOval(
                color = DropletGlassTint.copy(alpha = alpha * 0.62f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            // Specular catch-light highlight
            drawCircle(
                color = Color.White.copy(alpha = (alpha * 1.35f).coerceAtMost(0.86f)),
                radius = (rx * 0.36f).coerceAtLeast(0.85f),
                center = Offset(cx - rx * 0.26f, cy - ry * 0.25f)
            )
        }
    }

    private companion object {
        val DropletGlassTint = Color(0xFFEAF6FF)
    }
}

/**
 * Adaptive accents and deep glass tint extracted from an AI scenic backdrop image.
 */
@Immutable
data class AdaptiveBackdropPalette(
    val primaryAccentArgb: Int,
    val secondaryAccentArgb: Int,
    val deepTintArgb: Int
)

private const val DEFAULT_PRIMARY_ACCENT_ARGB: Int = 0xFF60CFFF.toInt()
private const val DEFAULT_SECONDARY_ACCENT_ARGB: Int = 0xFFFFC166.toInt()
private const val DEFAULT_DEEP_TINT_ARGB: Int = 0xFF0D1B32.toInt()

/**
 * Pure JVM adaptive palette extractor that analyzes an ARGB pixel buffer and computes a
 * luminous primary accent, a harmonious/contrasting secondary accent, and a rich dark glass tint.
 */
fun extractAdaptiveBackdropPalette(argbPixels: IntArray): AdaptiveBackdropPalette {
    if (argbPixels.isEmpty()) {
        return AdaptiveBackdropPalette(
            primaryAccentArgb = DEFAULT_PRIMARY_ACCENT_ARGB,
            secondaryAccentArgb = DEFAULT_SECONDARY_ACCENT_ARGB,
            deepTintArgb = DEFAULT_DEEP_TINT_ARGB
        )
    }

    val binCount = 12
    val binWeight = DoubleArray(binCount)
    val binRed = DoubleArray(binCount)
    val binGreen = DoubleArray(binCount)
    val binBlue = DoubleArray(binCount)

    var opaqueCount = 0
    var sumR = 0.0
    var sumG = 0.0
    var sumB = 0.0
    var totalChromaWeight = 0.0

    val hsl = FloatArray(3)
    for (argb in argbPixels) {
        val a = (argb ushr 24) and 0xFF
        if (a < 128) continue
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF

        opaqueCount++
        sumR += r
        sumG += g
        sumB += b

        rgbToHsl(r, g, b, hsl)
        val hue = hsl[0]
        val sat = hsl[1]
        val light = hsl[2]

        if (sat >= 0.08f) {
            // Favor vivid, mid-luminance colors for UI accents while keeping dark/bright tints represented
            val lumPreference = 1f - abs(light - 0.52f) * 1.15f
            val weight = (sat.toDouble() * sat.toDouble()) * max(0.18, lumPreference.toDouble())
            val bin = (((hue / 30f).toInt()) % binCount + binCount) % binCount
            binWeight[bin] += weight
            binRed[bin] += r * weight
            binGreen[bin] += g * weight
            binBlue[bin] += b * weight
            totalChromaWeight += weight
        }
    }

    if (opaqueCount == 0) {
        return AdaptiveBackdropPalette(
            primaryAccentArgb = DEFAULT_PRIMARY_ACCENT_ARGB,
            secondaryAccentArgb = DEFAULT_SECONDARY_ACCENT_ARGB,
            deepTintArgb = DEFAULT_DEEP_TINT_ARGB
        )
    }

    val avgR = (sumR / opaqueCount).roundToInt().coerceIn(0, 255)
    val avgG = (sumG / opaqueCount).roundToInt().coerceIn(0, 255)
    val avgB = (sumB / opaqueCount).roundToInt().coerceIn(0, 255)
    rgbToHsl(avgR, avgG, avgB, hsl)
    val avgHue = hsl[0]
    val avgSat = hsl[1]

    // Monochrome / very low saturation fallback
    if (totalChromaWeight < opaqueCount * 0.004) {
        val deepTint = hslToArgb(avgHue, min(avgSat, 0.10f), 0.12f)
        val primary = hslToArgb(avgHue, min(avgSat, 0.14f), 0.74f)
        val secondary = hslToArgb((avgHue + 35f) % 360f, min(avgSat, 0.10f), 0.58f)
        return AdaptiveBackdropPalette(
            primaryAccentArgb = primary,
            secondaryAccentArgb = secondary,
            deepTintArgb = deepTint
        )
    }

    var primaryBin = 0
    for (i in 1 until binCount) {
        if (binWeight[i] > binWeight[primaryBin]) {
            primaryBin = i
        }
    }

    val primaryAvgR = (binRed[primaryBin] / binWeight[primaryBin]).roundToInt().coerceIn(0, 255)
    val primaryAvgG = (binGreen[primaryBin] / binWeight[primaryBin]).roundToInt().coerceIn(0, 255)
    val primaryAvgB = (binBlue[primaryBin] / binWeight[primaryBin]).roundToInt().coerceIn(0, 255)
    rgbToHsl(primaryAvgR, primaryAvgG, primaryAvgB, hsl)
    val primaryHue = hsl[0]
    val primarySat = hsl[1].coerceIn(0.48f, 0.90f)
    val primaryLight = hsl[2].coerceIn(0.56f, 0.72f)
    val primaryArgb = hslToArgb(primaryHue, primarySat, primaryLight)

    // Pick strongest distinct hue bin (>= 60 deg away) if meaningfully represented; else harmonious offset
    var secondaryBin = -1
    var bestSecondaryScore = 0.0
    for (i in 0 until binCount) {
        val binDist = min(abs(i - primaryBin), binCount - abs(i - primaryBin))
        if (binDist >= 2 && binWeight[i] > bestSecondaryScore) {
            bestSecondaryScore = binWeight[i]
            secondaryBin = i
        }
    }

    val secondaryArgb = if (secondaryBin >= 0 && bestSecondaryScore >= binWeight[primaryBin] * 0.12) {
        val secR = (binRed[secondaryBin] / binWeight[secondaryBin]).roundToInt().coerceIn(0, 255)
        val secG = (binGreen[secondaryBin] / binWeight[secondaryBin]).roundToInt().coerceIn(0, 255)
        val secB = (binBlue[secondaryBin] / binWeight[secondaryBin]).roundToInt().coerceIn(0, 255)
        rgbToHsl(secR, secG, secB, hsl)
        hslToArgb(
            hue = hsl[0],
            sat = hsl[1].coerceIn(0.45f, 0.88f),
            light = hsl[2].coerceIn(0.58f, 0.74f)
        )
    } else {
        hslToArgb(
            hue = (primaryHue + 42f) % 360f,
            sat = (primarySat * 0.85f).coerceIn(0.38f, 0.82f),
            light = 0.68f
        )
    }

    val deepHue = if (avgSat >= 0.08f) avgHue else primaryHue
    val deepSat = max(avgSat * 0.75f, primarySat * 0.35f).coerceIn(0.18f, 0.50f)
    val deepTintArgb = hslToArgb(deepHue, deepSat, 0.13f)

    return AdaptiveBackdropPalette(
        primaryAccentArgb = primaryArgb,
        secondaryAccentArgb = secondaryArgb,
        deepTintArgb = deepTintArgb
    )
}

/**
 * Decodes a heavily downscaled sample of [filePath] on [Dispatchers.IO] and extracts
 * an [AdaptiveBackdropPalette], returning null if the file is missing or unreadable.
 */
suspend fun extractBackdropPaletteFromFile(filePath: String): AdaptiveBackdropPalette? =
    withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext null
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return@withContext null

        runCatching {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(filePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val targetMaxDim = 64
            var sampleSize = 1
            while (
                (bounds.outWidth / (sampleSize * 2)) >= targetMaxDim &&
                (bounds.outHeight / (sampleSize * 2)) >= targetMaxDim
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return@runCatching null
            try {
                val w = bitmap.width
                val h = bitmap.height
                if (w <= 0 || h <= 0) return@runCatching null
                val pixels = IntArray(w * h)
                bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                extractAdaptiveBackdropPalette(pixels)
            } finally {
                bitmap.recycle()
            }
        }.getOrNull()
    }

private fun rgbToHsl(r: Int, g: Int, b: Int, outHsl: FloatArray) {
    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val maxC = max(rf, max(gf, bf))
    val minC = min(rf, min(gf, bf))
    val delta = maxC - minC
    val l = (maxC + minC) * 0.5f

    val h: Float
    val s: Float
    if (delta < 1e-5f) {
        h = 0f
        s = 0f
    } else {
        s = delta / (1f - abs(2f * l - 1f)).coerceAtLeast(1e-5f)
        val rawHue = when (maxC) {
            rf -> ((gf - bf) / delta) % 6f
            gf -> ((bf - rf) / delta) + 2f
            else -> ((rf - gf) / delta) + 4f
        }
        val deg = rawHue * 60f
        h = if (deg < 0f) deg + 360f else deg
    }
    outHsl[0] = h
    outHsl[1] = s.coerceIn(0f, 1f)
    outHsl[2] = l.coerceIn(0f, 1f)
}

private fun hslToArgb(hue: Float, sat: Float, light: Float): Int {
    val h = ((hue % 360f) + 360f) % 360f
    val s = sat.coerceIn(0f, 1f)
    val l = light.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c * 0.5f

    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
