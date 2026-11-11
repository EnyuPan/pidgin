package ca.uwaterloo.cs346.pidgin.ui.sky

import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Camera
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.ScreenPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkyMapProjectionTest {
    private val width = 1000f
    private val height = 800f
    private val home = Camera()

    @Test
    fun `the map centre lands in the middle of the viewport`() {
        val centre = SkyMapProjection.toScreen(
            latitude = (SkyMapProjection.MIN_LATITUDE + SkyMapProjection.MAX_LATITUDE) / 2,
            longitude = (SkyMapProjection.MIN_LONGITUDE + SkyMapProjection.MAX_LONGITUDE) / 2,
            camera = home,
            viewportWidth = width,
            viewportHeight = height
        )

        assertEquals(width / 2, centre.x, absoluteTolerance = 0.01f)
        assertEquals(height / 2, centre.y, absoluteTolerance = 0.01f)
    }

    @Test
    fun `north is up and west is left`() {
        val waterloo = SkyMapProjection.toScreen(43.46, -80.52, home, width, height)
        val vancouver = SkyMapProjection.toScreen(49.28, -123.12, home, width, height)
        val mexicoCity = SkyMapProjection.toScreen(19.43, -99.13, home, width, height)

        assertTrue(vancouver.y < waterloo.y, "Vancouver lies north of Waterloo")
        assertTrue(vancouver.x < waterloo.x, "Vancouver lies west of Waterloo")
        assertTrue(mexicoCity.y > waterloo.y, "Mexico City lies south of Waterloo")
    }

    @Test
    fun `at zoom 1 the whole map fits the viewport`() {
        listOf(
            SkyMapProjection.MIN_LATITUDE to SkyMapProjection.MIN_LONGITUDE,
            SkyMapProjection.MAX_LATITUDE to SkyMapProjection.MAX_LONGITUDE
        ).forEach { (latitude, longitude) ->
            val point = SkyMapProjection.toScreen(latitude, longitude, home, width, height)
            val slack = 0.001f
            assertTrue(point.x in -slack..width + slack, "x ${point.x} stays inside the viewport")
            assertTrue(point.y in -slack..height + slack, "y ${point.y} stays inside the viewport")
        }
    }

    @Test
    fun `clamp keeps zoom within its range`() {
        assertEquals(
            SkyMapProjection.MAX_ZOOM,
            SkyMapProjection.clamp(home.copy(zoom = 100f), width, height).zoom
        )
        assertEquals(
            SkyMapProjection.MIN_ZOOM,
            SkyMapProjection.clamp(home.copy(zoom = 0.01f), width, height).zoom
        )
    }

    @Test
    fun `clamp recentres a camera dragged off the map`() {
        val lost = home.copy(centerLatitude = 89.0, centerLongitude = 0.0, zoom = 4f)

        val found = SkyMapProjection.clamp(lost, width, height)

        assertTrue(found.centerLatitude <= SkyMapProjection.MAX_LATITUDE)
        assertTrue(found.centerLongitude <= SkyMapProjection.MAX_LONGITUDE)
        assertTrue(found.centerLongitude >= SkyMapProjection.MIN_LONGITUDE)
    }

    @Test
    fun `panning moves the view the way the finger drags`() {
        val zoomedIn = SkyMapProjection.clamp(home.copy(zoom = 4f), width, height)

        // Dragging the map west (finger left) brings more east into view.
        val draggedWest = SkyMapProjection.pan(zoomedIn, -200f, 0f, width, height)

        assertTrue(draggedWest.centerLongitude > zoomedIn.centerLongitude)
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
