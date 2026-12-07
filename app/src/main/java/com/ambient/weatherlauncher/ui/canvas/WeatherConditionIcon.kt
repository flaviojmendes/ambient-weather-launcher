package com.ambient.weatherlauncher.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun WeatherConditionIcon(
    weatherId: Int,
    isNight: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension

        when {
            weatherId == 800 -> {
                if (isNight) {
                    drawMoon(center = Offset(w * 0.5f, h * 0.5f), radius = minDim * 0.34f)
                } else {
                    drawSun(center = Offset(w * 0.5f, h * 0.5f), radius = minDim * 0.25f)
                }
            }

            weatherId in 801..802 -> {
                if (isNight) {
                    drawMoon(center = Offset(w * 0.34f, h * 0.36f), radius = minDim * 0.22f)
                } else {
                    drawSun(center = Offset(w * 0.34f, h * 0.36f), radius = minDim * 0.17f)
                }
                drawCloud(
                    origin = Offset(w * 0.24f, h * 0.38f),
                    width = w * 0.64f,
                    height = h * 0.38f,
                    color = Color(0xFFF3F8FF)
                )
            }

            weatherId in 803..804 -> {
                drawCloud(
                    origin = Offset(w * 0.26f, h * 0.24f),
                    width = w * 0.56f,
                    height = h * 0.32f,
                    color = Color(0xFFB5C7DF)
                )
                drawCloud(
                    origin = Offset(w * 0.14f, h * 0.38f),
                    width = w * 0.72f,
                    height = h * 0.40f,
                    color = Color(0xFFEAF2FF)
                )
            }

            weatherId in 200..232 -> {
                drawCloud(
                    origin = Offset(w * 0.14f, h * 0.18f),
                    width = w * 0.72f,
                    height = h * 0.40f,
                    color = Color(0xFFD1DDF0)
                )
                drawLightningBolt(w, h)
                drawRainStreaks(w, h, count = 2, startYFrac = 0.64f, color = Color(0xFF7AC5FF))
            }

            weatherId in 300..599 -> {
                drawCloud(
                    origin = Offset(w * 0.14f, h * 0.18f),
                    width = w * 0.72f,
                    height = h * 0.40f,
                    color = Color(0xFFDCE9FC)
                )
                drawRainStreaks(
                    w,
                    h,
                    count = if (weatherId in 502..504) 4 else 3,
                    startYFrac = 0.64f,
                    color = Color(0xFF7AC5FF)
                )
            }

            weatherId in 600..699 -> {
                drawCloud(
                    origin = Offset(w * 0.14f, h * 0.18f),
                    width = w * 0.72f,
                    height = h * 0.40f,
                    color = Color(0xFFE9F2FF)
                )
                drawSnowDots(w, h)
            }

            else -> {
                drawCloud(
                    origin = Offset(w * 0.18f, h * 0.22f),
                    width = w * 0.64f,
                    height = h * 0.34f,
                    color = Color(0xFFD2E0F2)
                )
                drawMistLines(w, h)
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE07D).copy(alpha = 0.45f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.9f
        ),
        radius = radius * 1.9f,
        center = center
    )
    drawCircle(
        color = Color(0xFFFFC94D),
        radius = radius,
        center = center
    )
    val rayCount = 8
    val innerR = radius * 1.28f
    val outerR = radius * 1.68f
    for (i in 0 until rayCount) {
        val angle = (i * Math.PI * 2.0 / rayCount)
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            color = Color(0xFFFFD86E),
            start = Offset(center.x + dx * innerR, center.y + dy * innerR),
            end = Offset(center.x + dx * outerR, center.y + dy * outerR),
            strokeWidth = (radius * 0.18f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMoon(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF9AC4FF).copy(alpha = 0.28f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.7f
        ),
        radius = radius * 1.7f,
        center = center
    )
    val moonPath = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius,
                center.y - radius,
                center.x + radius,
                center.y + radius
            )
        )
    }
    val cutoutPath = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius * 0.2f,
                center.y - radius * 1.15f,
                center.x + radius * 1.35f,
                center.y + radius * 0.65f
            )
        )
    }
    val crescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moonPath, cutoutPath)
    drawPath(crescent, color = Color(0xFFE7F0FF))
}

private fun DrawScope.drawCloud(
    origin: Offset,
    width: Float,
    height: Float,
    color: Color
) {
    val baseHeight = height * 0.54f
    val baseY = origin.y + height - baseHeight
    drawRoundRect(
        color = color,
        topLeft = Offset(origin.x, baseY),
        size = Size(width, baseHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(baseHeight * 0.5f, baseHeight * 0.5f)
    )
    drawCircle(
        color = color,
        radius = height * 0.42f,
        center = Offset(origin.x + width * 0.34f, origin.y + height * 0.46f)
    )
    drawCircle(
        color = color,
        radius = height * 0.48f,
        center = Offset(origin.x + width * 0.58f, origin.y + height * 0.38f)
    )
}

private fun DrawScope.drawRainStreaks(
    w: Float,
    h: Float,
    count: Int,
    startYFrac: Float,
    color: Color
) {
    val startY = h * startYFrac
    val endY = h * 0.86f
    val span = w * 0.46f
    val left = w * 0.27f
    val stroke = (w * 0.055f).coerceAtLeast(1.8f)

    for (i in 0 until count) {
        val x = left + if (count == 1) span * 0.5f else span * (i.toFloat() / (count - 1))
        drawLine(
            color = color,
            start = Offset(x, startY),
            end = Offset(x - w * 0.05f, endY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightningBolt(w: Float, h: Float) {
    val path = Path().apply {
        moveTo(w * 0.53f, h * 0.54f)
        lineTo(w * 0.43f, h * 0.72f)
        lineTo(w * 0.52f, h * 0.72f)
        lineTo(w * 0.46f, h * 0.90f)
    }
    drawPath(
        path = path,
        color = Color(0xFFFFD54F),
        style = Stroke(
            width = (w * 0.065f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawSnowDots(w: Float, h: Float) {
    val positions = listOf(
        Offset(w * 0.32f, h * 0.70f),
        Offset(w * 0.50f, h * 0.76f),
        Offset(w * 0.68f, h * 0.70f),
        Offset(w * 0.41f, h * 0.84f),
        Offset(w * 0.59f, h * 0.84f)
    )
    val radius = (w * 0.045f).coerceAtLeast(1.8f)
    for (pos in positions) {
        drawCircle(color = Color(0xFFF3F8FF), radius = radius, center = pos)
    }
}

private fun DrawScope.drawMistLines(w: Float, h: Float) {
    val stroke = (w * 0.055f).coerceAtLeast(1.8f)
    listOf(0.64f, 0.74f, 0.84f).forEachIndexed { idx, yFrac ->
        val inset = if (idx % 2 == 0) 0.18f else 0.24f
        drawLine(
            color = Color(0xFFC5D7EE).copy(alpha = 0.85f),
            start = Offset(w * inset, h * yFrac),
            end = Offset(w * (1f - inset), h * yFrac),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
