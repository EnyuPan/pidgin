package ca.uwaterloo.cs346.pidgin.ui.sky

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The Sky map's geometry, done the way every street map is (Google, Apple, OpenStreetMap):
 * Web Mercator, where the whole world at zoom z is a square of tileSize * 2^z pixels cut
 * into 256-pixel tiles. On top of that sit a camera held over North America, pinch and
 * scroll zoom around a point, which tiles cover the screen, and Find My-style clustering
 * of pins. Pure math, no Compose, so every rule here is unit-testable.
 */
object SkyMapProjection {
    // The map holds Canada, the United States and Mexico, with a little sea around them.
    const val MIN_LATITUDE = 12.0
    const val MAX_LATITUDE = 74.0
    const val MIN_LONGITUDE = -170.0
    const val MAX_LONGITUDE = -50.0

    /** As close as the camera goes: a few blocks across the screen. */
    const val MAX_ZOOM = 17.0

    /**
     * The finest tiles the basemap has. Closer than this, the level-16 tiles are stretched
     * rather than asking for tiles that do not exist.
     */
    const val MAX_TILE_LEVEL = 16

    /** Where the camera looks and how closely. Zoom is continuous, like pinching. */
    data class Camera(
        val centerLatitude: Double = 45.0,
        val centerLongitude: Double = -100.0,
        val zoom: Double = 0.0
    )

    /** The map's on-screen size, and how big one tile is drawn at a whole zoom level. */
    data class Viewport(val width: Float, val height: Float, val tileSize: Float)

    data class ScreenPoint(val x: Float, val y: Float)

    /** A basemap tile's address: zoom level, then column and row of that level's grid. */
    data class TileKey(val zoom: Int, val x: Int, val y: Int) {
        /** The tile one level up that this one is a quarter of. */
        val parent: TileKey? get() = if (zoom == 0) null else TileKey(zoom - 1, x / 2, y / 2)
    }

    /** A tile and the square of screen it covers. */
    data class PlacedTile(val key: TileKey, val left: Float, val top: Float, val size: Float)

    /** Pins close enough on screen to read as one, drawn as a single bubble. */
    data class Cluster<T>(val members: List<T>, val center: ScreenPoint)

    fun worldSize(zoom: Double, tileSize: Float): Double = tileSize * 2.0.pow(zoom)

    fun worldX(longitude: Double, zoom: Double, tileSize: Float): Double =
        (longitude + 180) / 360 * worldSize(zoom, tileSize)

    fun worldY(latitude: Double, zoom: Double, tileSize: Float): Double {
        val radians = latitude * PI / 180
        val mercator = ln(tan(radians) + 1 / cos(radians))
        return (1 - mercator / PI) / 2 * worldSize(zoom, tileSize)
    }

    fun longitudeAt(worldX: Double, zoom: Double, tileSize: Float): Double =
        worldX / worldSize(zoom, tileSize) * 360 - 180

    fun latitudeAt(worldY: Double, zoom: Double, tileSize: Float): Double {
        val n = PI * (1 - 2 * worldY / worldSize(zoom, tileSize))
        return atan(sinh(n)) * 180 / PI
    }

    /**
     * The zoom at which all of North America just fits the viewport, but never so far out
     * that the whole world is narrower than the viewport (which would leave a blank strip).
     */
    fun minZoom(viewport: Viewport): Double {
        val width = worldX(MAX_LONGITUDE, 0.0, viewport.tileSize) -
            worldX(MIN_LONGITUDE, 0.0, viewport.tileSize)
        val height = worldY(MIN_LATITUDE, 0.0, viewport.tileSize) -
            worldY(MAX_LATITUDE, 0.0, viewport.tileSize)
        val fitsContinent = log2(min(viewport.width / width, viewport.height / height))
        val coversWidth = log2(viewport.width / viewport.tileSize.toDouble())
        return max(fitsContinent, coversWidth)
    }

    /** The whole continent in view: where the Sky opens. */
    fun home(viewport: Viewport): Camera = clamp(Camera(), viewport)

    /**
     * Keeps the camera over North America: zoom stays between the whole continent and
     * street level, and the view cannot drift off into empty ocean. When the window is
     * wider than the continent, the view also stays inside the world's edges, so the map
     * never runs past the date line into a blank strip where no tiles exist.
     */
    fun clamp(camera: Camera, viewport: Viewport): Camera {
        val tile = viewport.tileSize
        val zoom = camera.zoom.coerceIn(minZoom(viewport), MAX_ZOOM)
        val world = worldSize(zoom, tile)
        val halfWidth = viewport.width / 2.0
        val halfHeight = viewport.height / 2.0
        val x = centred(
            worldX(camera.centerLongitude, zoom, tile),
            worldX(MIN_LONGITUDE, zoom, tile),
            worldX(MAX_LONGITUDE, zoom, tile),
            halfWidth
        ).let { centred(it, 0.0, world, halfWidth) }
        val y = centred(
            worldY(camera.centerLatitude, zoom, tile),
            worldY(MAX_LATITUDE, zoom, tile),
            worldY(MIN_LATITUDE, zoom, tile),
            halfHeight
        ).let { centred(it, 0.0, world, halfHeight) }
        return Camera(latitudeAt(y, zoom, tile), longitudeAt(x, zoom, tile), zoom)
    }

    fun toScreen(
        latitude: Double,
        longitude: Double,
        camera: Camera,
        viewport: Viewport
    ): ScreenPoint {
        val tile = viewport.tileSize
        val zoom = camera.zoom
        val x = worldX(longitude, zoom, tile) - worldX(camera.centerLongitude, zoom, tile)
        val y = worldY(latitude, zoom, tile) - worldY(camera.centerLatitude, zoom, tile)
        return ScreenPoint((x + viewport.width / 2).toFloat(), (y + viewport.height / 2).toFloat())
    }

    /** Moves the map with a drag of ([dx], [dy]) pixels, keeping it over the continent. */
    fun pan(camera: Camera, dx: Float, dy: Float, viewport: Viewport): Camera {
        val from = clamp(camera, viewport)
        val tile = viewport.tileSize
        val x = worldX(from.centerLongitude, from.zoom, tile) - dx
        val y = worldY(from.centerLatitude, from.zoom, tile) - dy
        return clamp(
            Camera(latitudeAt(y, from.zoom, tile), longitudeAt(x, from.zoom, tile), from.zoom),
            viewport
        )
    }

    /**
     * Zooms by [factor] keeping the spot under ([focusX], [focusY]) fixed, the way a pinch
     * or a scroll wheel zooms into the place between your fingers or under the cursor.
     */
    fun zoomAround(
        camera: Camera,
        factor: Double,
        focusX: Float,
        focusY: Float,
        viewport: Viewport
    ): Camera {
        val from = clamp(camera, viewport)
        val tile = viewport.tileSize
        val zoom = (from.zoom + log2(factor)).coerceIn(minZoom(viewport), MAX_ZOOM)
        val offsetX = focusX - viewport.width / 2.0
        val offsetY = focusY - viewport.height / 2.0
        val scale = 2.0.pow(zoom - from.zoom)
        val focusWorldX = worldX(from.centerLongitude, from.zoom, tile) + offsetX
        val focusWorldY = worldY(from.centerLatitude, from.zoom, tile) + offsetY
        val x = focusWorldX * scale - offsetX
        val y = focusWorldY * scale - offsetY
        return clamp(Camera(latitudeAt(y, zoom, tile), longitudeAt(x, zoom, tile), zoom), viewport)
    }

    /**
     * The tiles that cover the viewport, at the whole zoom level just below the camera's,
     * stretched by the fraction left over so the map zooms smoothly between levels.
     */
    fun visibleTiles(camera: Camera, viewport: Viewport): List<PlacedTile> {
        val tile = viewport.tileSize
        val level = floor(camera.zoom).toInt().coerceIn(0, MAX_TILE_LEVEL)
        val scale = 2.0.pow(camera.zoom - level)
        val centerX = worldX(camera.centerLongitude, level.toDouble(), tile)
        val centerY = worldY(camera.centerLatitude, level.toDouble(), tile)
        val left = centerX - viewport.width / 2 / scale
        val top = centerY - viewport.height / 2 / scale
        val last = (1 shl level) - 1
        val firstColumn = floor(left / tile).toInt().coerceAtLeast(0)
        val lastColumn = floor((left + viewport.width / scale) / tile).toInt().coerceAtMost(last)
        val firstRow = floor(top / tile).toInt().coerceAtLeast(0)
        val lastRow = floor((top + viewport.height / scale) / tile).toInt().coerceAtMost(last)
        return buildList {
            for (row in firstRow..lastRow) {
                for (column in firstColumn..lastColumn) {
                    add(
                        PlacedTile(
                            key = TileKey(level, column, row),
                            left = ((column * tile - left) * scale).toFloat(),
                            top = ((row * tile - top) * scale).toFloat(),
                            size = (tile * scale).toFloat()
                        )
                    )
                }
            }
        }
    }

    /**
     * Groups pins that sit within [radiusPixels] of one another, as Find My and Life360
     * merge nearby people into one bubble when zoomed out. Each cluster sits at the
     * average of its members.
     */
    fun <T> cluster(pins: List<Pair<T, ScreenPoint>>, radiusPixels: Float): List<Cluster<T>> {
        val groups = mutableListOf<MutableList<Pair<T, ScreenPoint>>>()
        pins.forEach { pin ->
            val group = groups.firstOrNull {
                distance(it.first().second, pin.second) <= radiusPixels
            }
            if (group != null) group += pin else groups += mutableListOf(pin)
        }
        return groups.map { group ->
            Cluster(
                members = group.map { it.first },
                center = ScreenPoint(
                    group.map { it.second.x }.average().toFloat(),
                    group.map { it.second.y }.average().toFloat()
                )
            )
        }
    }

    /**
     * The bend of a flight path from [from] to [to]: a gentle bow upward, like the
     * wireframe's flight lines, so a route reads as a pigeon's arc rather than a ruler line.
     */
    fun arcControl(from: ScreenPoint, to: ScreenPoint): ScreenPoint {
        val dx = to.x - from.x
        val dy = to.y - from.y
        return ScreenPoint(
            (from.x + to.x) / 2 + dy * ARC_BOW,
            (from.y + to.y) / 2 - abs(dx) * ARC_BOW
        )
    }

    /** Where along the flight arc a pigeon is, [progress] of the way from [from] to [to]. */
    fun arcPoint(from: ScreenPoint, to: ScreenPoint, progress: Float): ScreenPoint {
        val control = arcControl(from, to)
        val t = progress.coerceIn(0f, 1f)
        val u = 1 - t
        return ScreenPoint(
            u * u * from.x + 2 * u * t * control.x + t * t * to.x,
            u * u * from.y + 2 * u * t * control.y + t * t * to.y
        )
    }

    /** Angle in degrees of the flight arc tangent at [progress] (0..1) from [from] to [to]. */
    fun arcAngle(from: ScreenPoint, to: ScreenPoint, progress: Float): Float {
        val control = arcControl(from, to)
        val t = progress.coerceIn(0f, 1f)
        val dx = 2 * (1 - t) * (control.x - from.x) + 2 * t * (to.x - control.x)
        val dy = 2 * (1 - t) * (control.y - from.y) + 2 * t * (to.y - control.y)
        if (dx == 0f && dy == 0f) {
            val fallbackDx = to.x - from.x
            val fallbackDy = to.y - from.y
            return (atan2(fallbackDy.toDouble(), fallbackDx.toDouble()) * 180.0 / PI).toFloat()
        }
        return (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
    }

    private const val ARC_BOW = 0.25f

    /** The pin at ([xPixels], [yPixels]), if any lies within [radiusPixels] of the tap. */
    fun <T> hitTest(
        xPixels: Float,
        yPixels: Float,
        pins: List<Pair<T, ScreenPoint>>,
        radiusPixels: Float
    ): T? = pins
        .map { (pin, point) -> pin to distance(point, ScreenPoint(xPixels, yPixels)) }
        .filter { (_, distance) -> distance <= radiusPixels }
        .minByOrNull { (_, distance) -> distance }
        ?.first

    private fun distance(a: ScreenPoint, b: ScreenPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun centred(value: Double, min: Double, max: Double, halfVisible: Double): Double {
        val lower = min + halfVisible
        val upper = max - halfVisible
        return if (lower >= upper) (min + max) / 2 else value.coerceIn(lower, upper)
    }
}
