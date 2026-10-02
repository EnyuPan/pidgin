package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.model.GreatCircle
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.toRadians
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.FlightUi
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A latitude and longitude in degrees. Longitude may run past ±180 on unwrapped paths. */
internal data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * Points along the great circle from [origin] to [destination]. Longitudes are
 * "unwrapped" so a flight across the Pacific stays one smooth line instead of jumping
 * from one edge of the map to the other.
 */
internal fun arcPoints(origin: Place, destination: Place, steps: Int = 48): List<GeoPoint> {
    val points = ArrayList<GeoPoint>(steps + 1)
    var previousLon = origin.longitude
    for (i in 0..steps) {
        val (lat, lon) = GreatCircle.interpolate(origin, destination, i / steps.toDouble())
        val unwrapped = closestLongitude(lon, previousLon)
        points += GeoPoint(lat, unwrapped)
        previousLon = unwrapped
    }
    return points
}

/** [lon] shifted by whole turns so it is as close as possible to [reference]. */
internal fun closestLongitude(lon: Double, reference: Double): Double {
    var result = lon
    while (result - reference > 180) result -= 360
    while (reference - result > 180) result += 360
    return result
}

/**
 * The part of the globe the map shows, and how to turn a point into canvas pixels. Uses
 * a simple equirectangular projection, squeezed by cos(latitude) so shapes near the
 * middle of the view keep roughly the right proportions.
 */
internal data class MapView(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    private val lonScale: Double
        get() {
            val midLat = ((minLat + maxLat) / 2).toRadians()
            return cos(midLat).coerceAtLeast(0.2)
        }

    /**
     * This view grown around its centre (never shrunk) to the canvas's shape, so the map
     * fills its box instead of leaving empty bands.
     */
    fun filling(width: Float, height: Float): MapView {
        val spanX = (maxLon - minLon) * lonScale
        val spanY = maxLat - minLat
        val canvasRatio = width / height
        return if (spanX / spanY > canvasRatio) {
            val grownSpanY = spanX / canvasRatio
            val mid = (minLat + maxLat) / 2
            copy(minLat = mid - grownSpanY / 2, maxLat = mid + grownSpanY / 2)
        } else {
            val grownSpanLon = spanY * canvasRatio / lonScale
            val mid = (minLon + maxLon) / 2
            copy(minLon = mid - grownSpanLon / 2, maxLon = mid + grownSpanLon / 2)
        }
    }

    fun project(point: GeoPoint, width: Float, height: Float): Offset {
        val spanX = (maxLon - minLon) * lonScale
        val spanY = maxLat - minLat
        val scale = min(width / spanX, height / spanY)
        val offsetX = (width - spanX * scale) / 2
        val offsetY = (height - spanY * scale) / 2
        val x = offsetX + (point.longitude - minLon) * lonScale * scale
        val y = offsetY + (maxLat - point.latitude) * scale
        return Offset(x.toFloat(), y.toFloat())
    }

    companion object {
        val World = MapView(minLat = -55.0, maxLat = 75.0, minLon = -170.0, maxLon = 190.0)

        /** A view that fits every point with some margin, or the whole world if empty. */
        fun fitting(points: List<GeoPoint>, padding: Double = 10.0): MapView {
            if (points.isEmpty()) return World
            var minLat = points.minOf { it.latitude } - padding
            var maxLat = points.maxOf { it.latitude } + padding
            var minLon = points.minOf { it.longitude } - padding
            var maxLon = points.maxOf { it.longitude } + padding
            // Keep very short flights from zooming in absurdly far.
            val minSpan = 30.0
            if (maxLat - minLat < minSpan) {
                val mid = (minLat + maxLat) / 2
                minLat = mid - minSpan / 2
                maxLat = mid + minSpan / 2
            }
            if (maxLon - minLon < minSpan) {
                val mid = (minLon + maxLon) / 2
                minLon = mid - minSpan / 2
                maxLon = mid + minSpan / 2
            }
            return MapView(max(minLat, -85.0), min(maxLat, 85.0), minLon, maxLon)
        }
    }
}

/**
 * Wireframe 6's ink-line map: no satellite tiles, just a faint graticule, each flight
 * as an arc, and a dot where the pigeon is now.
 */
@Composable
fun SkyMap(flights: List<FlightUi>, modifier: Modifier = Modifier) {
    val colors = PidginTheme.colors
    val arcs = flights.map { arcPoints(it.origin, it.destination) }
    val fitted = MapView.fitting(arcs.flatten())

    Canvas(modifier) {
        val view = fitted.filling(size.width, size.height)
        drawGraticule(view, colors.rule)
        flights.forEachIndexed { index, flight ->
            val arc = arcs[index]
            val split = (flight.progress * (arc.size - 1)).roundToInt().coerceIn(0, arc.size - 1)
            val flown = arc.subList(0, split + 1)
            val ahead = arc.subList(split, arc.size)
            drawPath(pathOf(flown, view), colors.ink, style = Stroke(width = 1.5.dp.toPx()))
            drawPath(
                pathOf(ahead, view),
                colors.ink2,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
            )
            val stroke = Stroke(width = 1.dp.toPx())
            drawCircle(
                colors.ink,
                3.dp.toPx(),
                view.project(arc.first(), size.width, size.height),
                style = stroke
            )
            drawCircle(
                colors.ink2,
                3.dp.toPx(),
                view.project(arc.last(), size.width, size.height),
                style = stroke
            )
            val now =
                GeoPoint(flight.latitude, closestLongitude(flight.longitude, arc[split].longitude))
            drawCircle(colors.accent, 4.5.dp.toPx(), view.project(now, size.width, size.height))
        }
    }
}

private fun DrawScope.pathOf(points: List<GeoPoint>, view: MapView): Path = Path().apply {
    points.forEachIndexed { i, point ->
        val p = view.project(point, size.width, size.height)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
}

private fun DrawScope.drawGraticule(view: MapView, color: androidx.compose.ui.graphics.Color) {
    val step = if (abs(view.maxLon - view.minLon) > 120) 30.0 else 15.0
    val stroke = 1.dp.toPx() * 0.6f
    // Only real latitudes get lines, even when the view is stretched past the poles.
    var lat = ceil(max(view.minLat, -80.0) / step) * step
    while (lat <= min(view.maxLat, 80.0)) {
        val a = view.project(GeoPoint(lat, view.minLon), size.width, size.height)
        val b = view.project(GeoPoint(lat, view.maxLon), size.width, size.height)
        drawLine(color, a, b, stroke)
        lat += step
    }
    var lon = floor(view.minLon / step) * step
    while (lon <= view.maxLon) {
        val a = view.project(GeoPoint(view.minLat, lon), size.width, size.height)
        val b = view.project(GeoPoint(view.maxLat, lon), size.width, size.height)
        drawLine(color, a, b, stroke)
        lon += step
    }
}
