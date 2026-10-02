package ca.uwaterloo.cs346.pidgin.ui.screens

import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SkyMapTest {
    @Test
    fun arcsAcrossThePacificNeverJumpFromOneEdgeOfTheMapToTheOther() {
        val arc = arcPoints(TestData.waterloo, TestData.seoul)

        arc.zipWithNext().forEach { (a, b) ->
            assertTrue(abs(a.longitude - b.longitude) < 30, "jump between $a and $b")
        }
        assertEquals(TestData.seoul.latitude, arc.last().latitude, 0.01)
    }

    @Test
    fun longitudesAreShiftedByWholeTurnsToSitNearAReference() {
        assertEquals(-233.0, closestLongitude(127.0, -170.0), 0.001)
        assertEquals(10.0, closestLongitude(10.0, 0.0), 0.001)
    }

    @Test
    fun theFittedViewContainsEveryPoint() {
        val points = arcPoints(TestData.waterloo, TestData.halifax)
        val view = MapView.fitting(points)

        points.forEach { point ->
            val p = view.project(point, 300f, 400f)
            assertTrue(p.x in 0f..300f && p.y in 0f..400f, "$point projected outside the map at $p")
        }
    }

    @Test
    fun fillingATallCanvasKeepsEveryPointAndReachesTheEdges() {
        val points = arcPoints(TestData.waterloo, TestData.seoul)
        val view = MapView.fitting(points).filling(300f, 600f)

        val projected = points.map { view.project(it, 300f, 600f) }
        assertTrue(projected.all { it.x in -0.5f..300.5f && it.y in -0.5f..600.5f })
        // Wide flights touch the left and right edges once the view matches the canvas.
        assertTrue(projected.minOf { it.x } < 40f && projected.maxOf { it.x } > 260f)
    }

    @Test
    fun anEmptySkyShowsTheWholeWorld() {
        assertEquals(MapView.World, MapView.fitting(emptyList<GeoPoint>()))
    }
}
