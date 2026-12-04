package ca.uwaterloo.cs346.pidgin.domain.sky

import kotlin.test.Test
import kotlin.test.assertEquals

class ApproximatePlacesTest {
    @Test
    fun `a position snaps to a coarse grid and takes the nearby city's name`() {
        // A street corner in uptown Waterloo.
        val place = ApproximatePlaces.near(Coordinates(43.46612, -80.52211))

        assertEquals(43.5, place.latitude)
        assertEquals(-80.5, place.longitude)
        assertEquals("geo:43.5,-80.5", place.id)
        assertEquals("Waterloo", place.name)
        assertEquals("Canada", place.country)
    }

    @Test
    fun `neighbours a few blocks apart land on the same public place`() {
        val one = ApproximatePlaces.near(Coordinates(43.4721, -80.5449))
        val other = ApproximatePlaces.near(Coordinates(43.4512, -80.4925))

        assertEquals(one, other)
    }

    @Test
    fun `far from any known city the place says it is only near one`() {
        // Thunder Bay, Ontario: no listed city within 40 km.
        val place = ApproximatePlaces.near(Coordinates(48.3809, -89.2477))

        assertEquals("Near Winnipeg", place.name)
    }

    @Test
    fun `the nearest city is always a city from the list`() {
        // Kitchener is a few km from Waterloo; Thunder Bay is far from every listed city.
        assertEquals("waterloo", ApproximatePlaces.nearestCity(Coordinates(43.4516, -80.4925)).id)
        assertEquals("winnipeg", ApproximatePlaces.nearestCity(Coordinates(48.3809, -89.2477)).id)
    }
}
