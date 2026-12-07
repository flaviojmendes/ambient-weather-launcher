package com.ambient.weatherlauncher.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Shared flagship spring curves and press targets so home, dock, drawer, widgets,
 * and sheets feel physically cohesive across the launcher.
 */
object FlagshipMotion {
    const val ICON_PRESS_SCALE: Float = 0.94f
    const val CHIP_PRESS_SCALE: Float = 0.965f
    const val SURFACE_PRESS_SCALE: Float = 0.98f
    const val PRESS_DAMPING: Float = 0.74f
    const val PRESS_STIFFNESS: Float = 820f

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = PRESS_DAMPING,
        stiffness = PRESS_STIFFNESS
    )

    fun <T> sheetSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 460f
    )

    fun <T> subtleSettleSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.90f,
        stiffness = 540f
    )
}

/**
 * Applies a calm, GPU-accelerated spring press scale (and optional micro-dim) tied to
 * [interactionSource], giving interactive tiles, pills, and cards flagship tactile feedback.
 */
@Composable
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = FlagshipMotion.SURFACE_PRESS_SCALE,
    pressedAlpha: Float = 0.94f,
    enabled: Boolean = true
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = enabled && isPressed
    val scale by animateFloatAsState(
        targetValue = if (active) pressedScale else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "tactilePressScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (active) pressedAlpha else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "tactilePressAlpha"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Combines [tactilePressScale], [clickable], and optional crisp clock-tick haptic feedback
 * for buttons, chips, rows, and interactive cards.
 */
@Composable
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = FlagshipMotion.SURFACE_PRESS_SCALE,
    pressedAlpha: Float = 0.94f,
    hapticOnTap: Boolean = false,
    showRipple: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val resolvedSource = interactionSource ?: remember { MutableInteractionSource() }
    val resolvedIndication = indication ?: if (showRipple) LocalIndication.current else null
    val view = LocalView.current
    return this
        .tactilePressScale(
            interactionSource = resolvedSource,
            pressedScale = pressedScale,
            pressedAlpha = pressedAlpha,
            enabled = enabled
        )
        .clickable(
            interactionSource = resolvedSource,
            indication = resolvedIndication,
            enabled = enabled,
            role = role
        ) {
            if (hapticOnTap) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onClick()
        }
}

/**
 * Calm, native-grade modal/sheet container surface with subtle vertical depth and a
 * crisp 0.75dp top-lit hairline border.
 */
fun Modifier.flagshipSheetSurface(
    shape: Shape,
    borderWidth: Dp = 0.75.dp
): Modifier {
    val spec = AmbientColors.currentSpec
    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            spec.dialogSurfaceElevated.copy(alpha = 0.97f),
            spec.dialogSurface.copy(alpha = 0.98f)
        )
    )
    val hairlineBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    return this
        .clip(shape)
        .background(surfaceBrush)
        .border(borderWidth, hairlineBrush, shape)
}

/**
 * Applies an atmospheric surface adapted to the active [EcosystemTheme]:
 * disciplined, quiet liquid-glass refraction for glass themes, or crisp architectural
 * surfaces for minimalist and modernist themes.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tintColor: Color = AmbientColors.currentSpec.surfaceSlate,
    surfaceAlpha: Float = 0.34f,
    borderWidth: Dp = 0.75.dp,
    highlightIntensity: Float = 1.0f,
    accentRim: Color? = AmbientColors.AccentSky,
    tiltX: Float = 0f,
    tiltY: Float = 0f
): Modifier {
    val spec = AmbientColors.currentSpec
    val safeAlpha = surfaceAlpha.coerceIn(0.04f, 0.90f)
    val hi = if (spec.usesLiquidGlassSpecular) {
        highlightIntensity.coerceIn(0f, 1.25f)
    } else {
        (highlightIntensity * 0.42f).coerceIn(0f, 0.70f)
    }
    val tx = if (tiltX.isFinite()) tiltX.coerceIn(-1f, 1f) else 0f
    val ty = if (tiltY.isFinite()) tiltY.coerceIn(-1f, 1f) else 0f
    val effectiveRim = accentRim ?: spec.specularRimTop
    val topLightBoost = (1f - ty * 0.24f).coerceIn(0.72f, 1.28f)
    val bottomLightBoost = (1f + ty * 0.24f).coerceIn(0.72f, 1.28f)
    val stopShift = (tx * 0.12f + ty * 0.08f).coerceIn(-0.16f, 0.16f)
    val midStop1 = (0.35f + stopShift).coerceIn(0.16f, 0.52f)
    val midStop2 = (0.72f + stopShift * 0.7f).coerceIn(midStop1 + 0.12f, 0.88f)

    val fillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = (0.075f * hi * topLightBoost).coerceAtMost(0.15f)),
            0.22f to tintColor.copy(alpha = (safeAlpha * 0.88f).coerceIn(0.04f, 0.86f)),
            1.0f to tintColor.copy(alpha = safeAlpha)
        )
    )
    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to spec.specularRimTop.copy(alpha = (0.38f * hi * topLightBoost).coerceAtMost(0.56f)),
            midStop1 to effectiveRim.copy(alpha = (0.16f * hi).coerceAtMost(0.30f)),
            midStop2 to Color.White.copy(alpha = 0.05f),
            1.0f to spec.specularRimBottom.copy(alpha = (0.20f * hi * bottomLightBoost).coerceAtMost(0.32f))
        )
    )
    val effectiveBorder = borderWidth.coerceAtMost(1.dp)
    return this
        .clip(shape)
        .background(fillBrush)
        .border(effectiveBorder, rimBrush, shape)
        .then(
            if (spec.usesLiquidGlassSpecular && hi > 0.05f) {
                Modifier.drawWithContent {
                    drawContent()
                    // Subtle dynamic tilt-reactive specular sheen wash across the glass plane
                    if (abs(tx) > 0.02f || abs(ty) > 0.02f) {
                        val sheenStart = Offset(
                            x = size.width * (0.25f + tx * 0.35f),
                            y = size.height * (0.0f + ty * 0.25f)
                        )
                        val sheenEnd = Offset(
                            x = size.width * (0.75f - tx * 0.35f),
                            y = size.height * (1.0f - ty * 0.25f)
                        )
                        val sheenAlpha = (0.048f * hi * (0.5f + 0.5f * maxOf(abs(tx), abs(ty)))).coerceAtMost(0.07f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = sheenAlpha),
                                    0.42f to Color.Transparent,
                                    1.0f to effectiveRim.copy(alpha = sheenAlpha * 0.55f)
                                ),
                                start = sheenStart,
                                end = sheenEnd
                            )
                        )
                    }
                    // Dynamic light-catching top rim specular streak that glides horizontally with tilt
                    val streakCenterFrac = (0.50f + tx * 0.24f).coerceIn(0.24f, 0.76f)
                    val streakStartX = ((streakCenterFrac - 0.36f).coerceIn(0.04f, 0.76f)) * size.width
                    val streakEndX = ((streakCenterFrac + 0.36f).coerceIn(0.24f, 0.96f)) * size.width
                    val streakY = 0.75.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (0.16f * hi * topLightBoost).coerceAtMost(0.26f)),
                                Color.Transparent
                            ),
                            startX = streakStartX,
                            endX = streakEndX
                        ),
                        start = Offset(streakStartX, streakY),
                        end = Offset(streakEndX, streakY),
                        strokeWidth = 0.65.dp.toPx()
                    )
                }
            } else {
                Modifier
            }
        )
}

/**
 * Composable tilt-aware [liquidGlassSurface] that automatically subscribes to [LocalDeviceTiltState]
 * so specular glass rims and catch-light streaks respond smoothly as the user tilts their device.
 */
@Composable
fun Modifier.spatialLiquidGlassSurface(
    shape: Shape,
    tintColor: Color = AmbientColors.currentSpec.surfaceSlate,
    surfaceAlpha: Float = 0.34f,
    borderWidth: Dp = 0.75.dp,
    highlightIntensity: Float = 1.0f,
    accentRim: Color? = AmbientColors.AccentSky
): Modifier {
    val tilt = LocalDeviceTiltState.current.value
    return this.liquidGlassSurface(
        shape = shape,
        tintColor = tintColor,
        surfaceAlpha = surfaceAlpha,
        borderWidth = borderWidth,
        highlightIntensity = highlightIntensity,
        accentRim = accentRim,
        tiltX = tilt.tiltX,
        tiltY = tilt.tiltY
    )
}

/**
 * Hardware-accelerated backdrop blur on Android 12+ (API 31+) for real liquid-glass refraction.
 */
fun Modifier.atmosphericBackdropBlur(radius: Dp): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.5.dp) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }
}
