package ca.uwaterloo.cs346.pidgin.ui.sky

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The ink-line Sky map's geometry: North America drawn with a simple equirectangular
 * projection (longitudes compressed by the cosine of the map's middle latitude so shapes
 * read roughly true), a camera that pans and zooms, and hit testing for pins. Pure math,
 * no Compose, so every rule here is unit-testable.
 */
object SkyMapProjection {
    // The map holds Canada, the United States and Mexico, with a little sea around them.
    const val MIN_LATITUDE = 12.0
    const val MAX_LATITUDE = 74.0
    const val MIN_LONGITUDE = -170.0
    const val MAX_LONGITUDE = -50.0

    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 8f

    private const val MID_LATITUDE = (MIN_LATITUDE + MAX_LATITUDE) / 2

    /** How much a degree of longitude is worth next to a degree of latitude here. */
    val longitudeShrink = cos(MID_LATITUDE * PI / 180)

    /** Where the map is looking and how closely. */
    data class Camera(
        val centerLatitude: Double = MID_LATITUDE,
        val centerLongitude: Double = (MIN_LONGITUDE + MAX_LONGITUDE) / 2,
        val zoom: Float = MIN_ZOOM
    )

    data class ScreenPoint(val x: Float, val y: Float)

    /** Pixels per degree of latitude: the whole map fits the viewport at zoom 1. */
    fun pixelsPerDegree(viewportWidth: Float, viewportHeight: Float, zoom: Float): Float {
        val fitWidth = viewportWidth / ((MAX_LONGITUDE - MIN_LONGITUDE) * longitudeShrink)
        val fitHeight = viewportHeight / (MAX_LATITUDE - MIN_LATITUDE)
        return min(fitWidth, fitHeight).toFloat() * zoom
    }

    fun toScreen(
        latitude: Double,
        longitude: Double,
        camera: Camera,
        viewportWidth: Float,
        viewportHeight: Float
    ): ScreenPoint {
        val scale = pixelsPerDegree(viewportWidth, viewportHeight, camera.zoom)
        val x = (longitude - camera.centerLongitude) * longitudeShrink * scale + viewportWidth / 2
        val y = (camera.centerLatitude - latitude) * scale + viewportHeight / 2
        return ScreenPoint(x.toFloat(), y.toFloat())
    }

    /**
     * Keeps the camera over the map: zoom stays within range, and the view cannot wander
     * off into empty sky. When the whole map fits one axis, that axis centres instead.
     */
    fun clamp(camera: Camera, viewportWidth: Float, viewportHeight: Float): Camera {
        val zoom = camera.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val scale = pixelsPerDegree(viewportWidth, viewportHeight, zoom)
        val halfVisibleLatitude = (viewportHeight / 2 / scale).toDouble()
        val halfVisibleLongitude = viewportWidth / 2 / scale / longitudeShrink
        return Camera(
            centerLatitude = centred(
                camera.centerLatitude,
                MIN_LATITUDE,
                MAX_LATITUDE,
                halfVisibleLatitude
            ),
            centerLongitude = centred(
                camera.centerLongitude,
                MIN_LONGITUDE,
                MAX_LONGITUDE,
                halfVisibleLongitude
            ),
            zoom = zoom
        )
    }

    /** Pans the camera by a drag of ([dxPixels], [dyPixels]) and keeps it over the map. */
    fun pan(
        camera: Camera,
        dxPixels: Float,
        dyPixels: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): Camera {
        val scale = pixelsPerDegree(viewportWidth, viewportHeight, camera.zoom)
        return clamp(
            camera.copy(
                centerLatitude = camera.centerLatitude + dyPixels / scale,
                centerLongitude = camera.centerLongitude - dxPixels / scale / longitudeShrink
            ),
            viewportWidth,
            viewportHeight
        )
    }

    /** The pin at ([xPixels], [yPixels]), if any lies within [radiusPixels] of the tap. */
    fun <T> hitTest(
        xPixels: Float,
        yPixels: Float,
        pins: List<Pair<T, ScreenPoint>>,
        radiusPixels: Float
    ): T? = pins
        .map { (pin, point) ->
            val dx = point.x - xPixels
            val dy = point.y - yPixels
            pin to sqrt(dx * dx + dy * dy)
        }
        .filter { (_, distance) -> distance <= radiusPixels }
        .minByOrNull { (_, distance) -> distance }
        ?.first

    private fun centred(value: Double, min: Double, max: Double, halfVisible: Double): Double {
        val lower = min + halfVisible
        val upper = max - halfVisible
        return if (lower >= upper) (min + max) / 2 else value.coerceIn(lower, upper)
    }
}
