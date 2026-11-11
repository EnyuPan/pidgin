package ca.uwaterloo.cs346.pidgin.ui.notification

import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class InAppNotificationTest {
    private val now = Instant.parse("2026-11-11T12:00:00Z")
    private val profile = Profile("profile-id", "writer", "Writer")
    private val unreadLetter = letter("unread-letter")
    private val readLetter = letter("read-letter").copy(readAt = now)
    private val receivedRequest = FriendRequest("received-request", profile, sentByMe = false)
    private val sentRequest = FriendRequest("sent-request", profile, sentByMe = true)

    @Test
    fun `unread letters notify before incoming friend requests`() {
        val notification = nextInAppNotification(
            letters = listOf(readLetter, unreadLetter),
            friendRequests = listOf(receivedRequest),
            dismissedIds = emptySet()
        )

        assertEquals(InAppNotification.LetterArrived(unreadLetter), notification)
    }

    @Test
    fun `only incoming pending requests notify`() {
        val notification = nextInAppNotification(
            letters = emptyList(),
            friendRequests = listOf(sentRequest, receivedRequest),
            dismissedIds = emptySet()
        )

        assertEquals(InAppNotification.FriendRequestReceived(receivedRequest), notification)
    }

    @Test
    fun `dismissed notification is skipped and read letters are ignored`() {
        val notification = nextInAppNotification(
            letters = listOf(readLetter, unreadLetter),
            friendRequests = listOf(receivedRequest),
            dismissedIds = setOf("letter:${unreadLetter.id}")
        )

        assertIs<InAppNotification.FriendRequestReceived>(notification)
    }

    @Test
    fun `no notification is returned when nothing is unread or incoming`() {
        val notification = nextInAppNotification(
            letters = listOf(readLetter),
            friendRequests = listOf(sentRequest),
            dismissedIds = emptySet()
        )

        assertNull(notification)
    }

    private fun letter(id: String) = Letter(
        id = id,
        senderId = profile.id,
        senderName = profile.displayName,
        senderHandle = profile.handle,
        recipientId = "recipient-id",
        recipientName = "Recipient",
        recipientHandle = "recipient",
        body = "A letter",
        writtenAt = now,
        sentAt = now,
        arrivesAt = now,
        origin = Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
        destination = Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
        distanceKm = 94.2
    )
}
