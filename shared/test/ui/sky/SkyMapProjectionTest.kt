package ca.uwaterloo.cs346.pidgin.ui.sky

import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Camera
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.ScreenPoint
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.TileKey
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Viewport
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyMapProjectionTest {
    private val viewport = Viewport(width = 1000f, height = 800f, tileSize = 256f)
    private val waterloo = Camera(43.4643, -80.5204, 11.0)
    private val slack = 0.01f

    @Test
    fun `mercator round trips a place`() {
        val zoom = 7.0
        val x = SkyMapProjection.worldX(-80.5204, zoom, 256f)
        val y = SkyMapProjection.worldY(43.4643, zoom, 256f)

        assertEquals(-80.5204, SkyMapProjection.longitudeAt(x, zoom, 256f), 1e-9)
        assertEquals(43.4643, SkyMapProjection.latitudeAt(y, zoom, 256f), 1e-9)
    }

    @Test
    fun `the home view fits all of north america`() {
        val home = SkyMapProjection.home(viewport)
        listOf(
            SkyMapProjection.MIN_LATITUDE to SkyMapProjection.MIN_LONGITUDE,
            SkyMapProjection.MAX_LATITUDE to SkyMapProjection.MAX_LONGITUDE
        ).forEach { (latitude, longitude) ->
            val point = SkyMapProjection.toScreen(latitude, longitude, home, viewport)
            assertTrue(point.x in -slack..viewport.width + slack, "x ${point.x} in view")
            assertTrue(point.y in -slack..viewport.height + slack, "y ${point.y} in view")
        }
    }

    @Test
    fun `north is up and west is left`() {
        val home = SkyMapProjection.home(viewport)
        val waterloo = SkyMapProjection.toScreen(43.46, -80.52, home, viewport)
        val vancouver = SkyMapProjection.toScreen(49.28, -123.12, home, viewport)
        val mexicoCity = SkyMapProjection.toScreen(19.43, -99.13, home, viewport)

        assertTrue(vancouver.y < waterloo.y, "Vancouver lies north of Waterloo")
        assertTrue(vancouver.x < waterloo.x, "Vancouver lies west of Waterloo")
        assertTrue(mexicoCity.y > waterloo.y, "Mexico City lies south of Waterloo")
    }

    @Test
    fun `clamp keeps zoom between the continent and street level`() {
        val minZoom = SkyMapProjection.minZoom(viewport)

        assertEquals(
            SkyMapProjection.MAX_ZOOM,
            SkyMapProjection.clamp(waterloo.copy(zoom = 40.0), viewport).zoom
        )
        assertEquals(minZoom, SkyMapProjection.clamp(waterloo.copy(zoom = 0.0), viewport).zoom)
    }

    @Test
    fun `clamp brings a camera lost at sea back over the continent`() {
        val lost = Camera(centerLatitude = -30.0, centerLongitude = 20.0, zoom = 6.0)

        val found = SkyMapProjection.clamp(lost, viewport)

        assertTrue(
            found.centerLatitude in SkyMapProjection.MIN_LATITUDE..SkyMapProjection.MAX_LATITUDE
        )
        assertTrue(
            found.centerLongitude in SkyMapProjection.MIN_LONGITUDE..SkyMapProjection.MAX_LONGITUDE
        )
    }

    @Test
    fun `panning moves the view the way the finger drags`() {
        // Dragging the map left brings more of the east into view.
        val dragged = SkyMapProjection.pan(waterloo, dx = -200f, dy = 0f, viewport = viewport)

        assertTrue(dragged.centerLongitude > waterloo.centerLongitude)
        assertEquals(waterloo.centerLatitude, dragged.centerLatitude, 1e-6)
    }

    @Test
    fun `zooming keeps the place under the fingers still`() {
        val focusX = 300f
        val focusY = 200f
        val before = waterloo
        // What lies under the fingers before zooming in.
        val tile = viewport.tileSize
        val focusLongitude = SkyMapProjection.longitudeAt(
            SkyMapProjection.worldX(before.centerLongitude, before.zoom, tile) +
                (focusX - viewport.width / 2),
            before.zoom,
            tile
        )
        val focusLatitude = SkyMapProjection.latitudeAt(
            SkyMapProjection.worldY(before.centerLatitude, before.zoom, tile) +
                (focusY - viewport.height / 2),
            before.zoom,
            tile
        )

        val after = SkyMapProjection.zoomAround(before, 2.0, focusX, focusY, viewport)
        val stillThere = SkyMapProjection.toScreen(focusLatitude, focusLongitude, after, viewport)

        assertEquals(before.zoom + 1, after.zoom, 1e-9)
        assertEquals(focusX, stillThere.x, 0.5f)
        assertEquals(focusY, stillThere.y, 0.5f)
    }

    @Test
    fun `visible tiles cover the whole viewport at the level below the camera`() {
        val camera = waterloo.copy(zoom = 11.4)

        val tiles = SkyMapProjection.visibleTiles(camera, viewport)

        assertTrue(tiles.all { it.key.zoom == floor(camera.zoom).toInt() })
        assertTrue(tiles.minOf { it.left } <= 0f)
        assertTrue(tiles.minOf { it.top } <= 0f)
        assertTrue(tiles.maxOf { it.left + it.size } >= viewport.width)
        assertTrue(tiles.maxOf { it.top + it.size } >= viewport.height)
    }

    @Test
    fun `a wide window zoomed all the way out is covered by tiles edge to edge`() {
        // A full-screen desktop window: much wider than North America at the minimum zoom.
        val wide = Viewport(width = 1875f, height = 906f, tileSize = 256f)
        listOf(
            SkyMapProjection.home(wide),
            SkyMapProjection.pan(SkyMapProjection.home(wide), dx = 5000f, dy = 0f, wide),
            SkyMapProjection.pan(SkyMapProjection.home(wide), dx = -5000f, dy = 0f, wide)
        ).forEach { camera ->
            val tiles = SkyMapProjection.visibleTiles(camera, wide)

            assertTrue(tiles.minOf { it.left } <= slack, "left edge ${tiles.minOf { it.left }}")
            assertTrue(tiles.maxOf { it.left + it.size } >= wide.width - slack, "right edge")
        }
    }

    @Test
    fun `waterloo sits in the expected street-map tile`() {
        // Standard slippy-map tile for Waterloo, Ontario at zoom 10.
        val camera = Camera(43.4643, -80.5204, 10.0)

        val tiles = SkyMapProjection.visibleTiles(camera, viewport)
        val centre = tiles.first { tile ->
            viewport.width / 2 in tile.left..(tile.left + tile.size) &&
                viewport.height / 2 in tile.top..(tile.top + tile.size)
        }

        assertEquals(TileKey(10, 282, 374), centre.key)
    }

    @Test
    fun `closer than the finest tiles, the finest tiles are stretched`() {
        val camera = SkyMapProjection.clamp(waterloo.copy(zoom = 30.0), viewport)

        val tiles = SkyMapProjection.visibleTiles(camera, viewport)

        assertEquals(SkyMapProjection.MAX_ZOOM, camera.zoom)
        assertTrue(tiles.all { it.key.zoom == SkyMapProjection.MAX_TILE_LEVEL })
        assertEquals(viewport.tileSize * 2, tiles.first().size)
    }

    @Test
    fun `a pigeon starts at the origin, ends at the destination, and arcs upward`() {
        val from = ScreenPoint(100f, 500f)
        val to = ScreenPoint(700f, 500f)

        assertEquals(from, SkyMapProjection.arcPoint(from, to, 0f))
        assertEquals(to, SkyMapProjection.arcPoint(from, to, 1f))
        val halfway = SkyMapProjection.arcPoint(from, to, 0.5f)
        assertEquals(400f, halfway.x, 0.01f)
        assertTrue(halfway.y < 500f, "the arc bows up, above the straight line")
    }

    @Test
    fun `flight arc angle tilts upward on ascent and downward on descent`() {
        val from = ScreenPoint(100f, 500f)
        val to = ScreenPoint(700f, 500f)

        val startAngle = SkyMapProjection.arcAngle(from, to, 0f)
        val midAngle = SkyMapProjection.arcAngle(from, to, 0.5f)
        val endAngle = SkyMapProjection.arcAngle(from, to, 1f)

        assertTrue(startAngle < 0f, "climbs upward on launch (negative y in screen coordinates)")
        assertEquals(0f, midAngle, 0.01f)
        assertTrue(
            endAngle > 0f,
            "descends downward on approach (positive y in screen coordinates)"
        )
    }

    @Test
    fun `a tile's parent is the quarter it came from`() {
        assertEquals(TileKey(9, 141, 187), TileKey(10, 282, 374).parent)
        assertNull(TileKey(0, 0, 0).parent)
    }

    @Test
    fun `nearby pins gather into one cluster and distant ones stay apart`() {
        val pins = listOf(
            "waterloo" to ScreenPoint(100f, 100f),
            "kitchener" to ScreenPoint(110f, 104f),
            "vancouver" to ScreenPoint(600f, 300f)
        )

        val clusters = SkyMapProjection.cluster(pins, radiusPixels = 40f)

        assertEquals(2, clusters.size)
        assertEquals(listOf("waterloo", "kitchener"), clusters[0].members)
        assertEquals(ScreenPoint(105f, 102f), clusters[0].center)
        assertEquals(listOf("vancouver"), clusters[1].members)
    }

    @Test
    fun `hit test picks the nearest pin within reach`() {
        val pins = listOf(
            "waterloo" to ScreenPoint(100f, 100f),
            "toronto" to ScreenPoint(110f, 100f),
            "vancouver" to ScreenPoint(500f, 500f)
        )

        assertEquals("waterloo", SkyMapProjection.hitTest(102f, 100f, pins, radiusPixels = 20f))
        assertEquals("toronto", SkyMapProjection.hitTest(109f, 100f, pins, radiusPixels = 20f))
        assertNull(SkyMapProjection.hitTest(300f, 300f, pins, radiusPixels = 20f))
    }
}
