package ca.uwaterloo.cs346.pidgin.ui.letter

import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RouteHintsTest {
    private val waterloo = letterPlaces.first { it.id == "waterloo" }
    private val noCity = Profile(id = "1", handle = "sam", displayName = "Sam")

    @Test
    fun `asks the sender to set a home city when they have none`() {
        assertEquals(
            "Set your home city in your profile so pigeons know where to fly from.",
            RouteHints.origin(senderHome = null)
        )
    }

    @Test
    fun `says nothing about the origin once the sender has a home city`() {
        assertNull(RouteHints.origin(senderHome = waterloo))
    }

    @Test
    fun `names a recipient with no home city`() {
        assertEquals(
            "@sam hasn't set a home city. Choose where it flies to.",
            RouteHints.destination(recipient = noCity, destination = null)
        )
    }

    @Test
    fun `says nothing once a destination is chosen`() {
        assertNull(RouteHints.destination(recipient = noCity, destination = waterloo))
    }

    @Test
    fun `says nothing about a recipient who has a home city or isn't known yet`() {
        assertNull(RouteHints.destination(noCity.copy(homeCity = waterloo), destination = null))
        assertNull(RouteHints.destination(recipient = null, destination = null))
    }
}
