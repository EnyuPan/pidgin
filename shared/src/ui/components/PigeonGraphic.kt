package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

val DefaultPigeonColor: Color = Color(0xFFA0A0A8)
val DefaultPigeonWingColor: Color = Color(0xFF707078)

/**
 * A graphic of a pigeon in flight, drawn centered on [center] and rotated
 * along the direction of flight ([angleDegrees]).
 */
fun DrawScope.drawPigeon(
    center: Offset,
    angleDegrees: Float = 0f,
    color: Color = DefaultPigeonColor,
    paperColor: Color = Color.White,
    size: Float = 24f,
    wingColor: Color = DefaultPigeonWingColor
) {
    val scale = size / 24f
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = angleDegrees, pivot = Offset.Zero)
    }) {
        val bodyPath = Path().apply {
            moveTo(12f * scale, 0f)
            lineTo(8f * scale, -2f * scale)
            lineTo(5f * scale, -2.5f * scale)
            // Top (left) wing leading edge curved outward
            quadraticTo(3f * scale, -9.5f * scale, -1f * scale, -13f * scale)
            // Top wing tip curve
            quadraticTo(-2.5f * scale, -13.5f * scale, -3.5f * scale, -12.5f * scale)
            // Top wing trailing edge curve
            quadraticTo(-3.8f * scale, -7.5f * scale, -5f * scale, -3f * scale)
            lineTo(-8f * scale, -2f * scale)
            lineTo(-13f * scale, -4.5f * scale)
            lineTo(-11.5f * scale, 0f)
            lineTo(-13f * scale, 4.5f * scale)
            lineTo(-8f * scale, 2f * scale)
            lineTo(-5f * scale, 3f * scale)
            // Bottom (right) wing trailing edge curve
            quadraticTo(-3.8f * scale, 7.5f * scale, -3.5f * scale, 12.5f * scale)
            // Bottom wing tip curve
            quadraticTo(-2.5f * scale, 13.5f * scale, -1f * scale, 13f * scale)
            // Bottom wing leading edge curved outward
            quadraticTo(3f * scale, 9.5f * scale, 5f * scale, 2.5f * scale)
            lineTo(8f * scale, 2f * scale)
            close()
        }

        // Paper halo / background outline so the pigeon stands out cleanly over dark lines or backgrounds
        drawPath(
            bodyPath,
            color = paperColor,
            style = Stroke(width = 3.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Main pigeon body
        drawPath(bodyPath, color = color)
        // Black border
        drawPath(
            bodyPath,
            color = Color.Black,
            style = Stroke(width = 1.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Wing fold lines
        val detailStroke = Stroke(width = 1f * scale, cap = StrokeCap.Round)
        val leftWingLine = Path().apply {
            moveTo(4f * scale, -2.5f * scale)
            quadraticTo(0.5f * scale, -6.5f * scale, -2f * scale, -10f * scale)
        }
        val rightWingLine = Path().apply {
            moveTo(4f * scale, 2.5f * scale)
            quadraticTo(0.5f * scale, 6.5f * scale, -2f * scale, 10f * scale)
        }
        drawPath(leftWingLine, color = wingColor, style = detailStroke)
        drawPath(rightWingLine, color = wingColor, style = detailStroke)

        // Black eyes
        drawCircle(
            color = Color.Black,
            radius = 1f * scale,
            center = Offset(7.5f * scale, -1.3f * scale)
        )
        drawCircle(
            color = Color.Black,
            radius = 1f * scale,
            center = Offset(7.5f * scale, 1.3f * scale)
        )
    }
}

/**
 * A standalone pigeon vector graphic composable.
 */
@Composable
fun Pigeon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    angleDegrees: Float = 0f,
    color: Color = DefaultPigeonColor,
    paperColor: Color = PidginTheme.colors.paper
) {
    Canvas(modifier.size(size)) {
        drawPigeon(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            angleDegrees = angleDegrees,
            color = color,
            paperColor = paperColor,
            size = this.size.minDimension
        )
    }
}

/**
 * A horizontal progress bar representing a pigeon in flight from origin to destination.
 */
@Composable
fun FlightProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    pigeonSize: Dp = 18.dp,
    showPigeon: Boolean = true
) {
    val colors = PidginTheme.colors
    val density = LocalDensity.current
    Canvas(modifier) {
        val pigeonSizePx = pigeonSize.toPx()
        val padding = pigeonSizePx / 2f
        val centerY = size.height / 2f
        val startX = padding
        val endX = size.width - padding
        val trackWidth = (endX - startX).coerceAtLeast(0f)
        val clampedProgress = progress.coerceIn(0f, 1f)
        val pigeonX = startX + trackWidth * clampedProgress
        val lineWidth = with(density) { 1.5.dp.toPx() }

        // Start (origin) and end (destination) markers
        drawCircle(
            color = colors.ink,
            radius = with(density) { 2.5.dp.toPx() },
            center = Offset(startX, centerY)
        )
        drawCircle(
            color = colors.ink,
            radius = with(density) { 2.5.dp.toPx() },
            center = Offset(endX, centerY),
            style = Stroke(width = lineWidth)
        )

        // Horizontal dashed flight line
        val dash = with(density) { 4.dp.toPx() }
        drawLine(
            color = colors.rule,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = lineWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f)
        )

        // Moving pigeon along the line facing forward (0 degrees)
        if (showPigeon) {
            drawPigeon(
                center = Offset(pigeonX, centerY),
                angleDegrees = 0f,
                color = DefaultPigeonColor,
                paperColor = colors.paper,
                size = pigeonSizePx
            )
        }
    }
}
