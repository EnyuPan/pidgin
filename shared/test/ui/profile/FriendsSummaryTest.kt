package ca.uwaterloo.cs346.pidgin.ui.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class FriendsSummaryTest {
    @Test
    fun `no friends and no requests`() {
        assertEquals("No friends yet.", friendsSummary(friendCount = 0, requestCount = 0))
    }

    @Test
    fun `one friend and one request are singular`() {
        assertEquals("1 friend, 1 request waiting.", friendsSummary(1, 1))
    }

    @Test
    fun `several friends and several requests are plural`() {
        assertEquals("4 friends, 2 requests waiting.", friendsSummary(4, 2))
    }
}
