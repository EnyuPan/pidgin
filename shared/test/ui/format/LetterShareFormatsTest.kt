package ca.uwaterloo.cs346.pidgin.ui.format

import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class LetterShareFormatsTest {
    private val letter = Letter(
        id = "letter-1",
        senderId = "daniel-id",
        senderName = "Daniel",
        senderHandle = "daniel",
        recipientId = "lacia-id",
        recipientName = "Lacia",
        recipientHandle = "lacia",
        body = "You asked what the light is like here.",
        writtenAt = Instant.parse("2026-09-11T12:00:00Z"),
        sentAt = Instant.parse("2026-09-11T12:00:00Z"),
        arrivesAt = Instant.parse("2026-09-16T12:00:00Z"),
        origin = letterPlaces.first { it.id == "london" },
        destination = letterPlaces.first { it.id == "waterloo" },
        distanceKm = 5700.4
    )

    @Test
    fun `share title names the sender`() {
        assertEquals("A letter from Daniel", LetterShareFormats.shareTitle(letter))
    }

    @Test
    fun `share text carries the letter and its flight`() {
        val text = LetterShareFormats.shareText(letter, TimeZone.UTC)

        assertEquals(
            """
            A letter from Daniel (@daniel)
            London · Friday, the 11th of September

            You asked what the light is like here.

            Sent by pigeon with Pidgin. Flew 5700 km from London to Waterloo.
            """.trimIndent(),
            text
        )
    }
}
