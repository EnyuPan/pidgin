package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.DeliveryTiming
import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Recipient
import ca.uwaterloo.cs346.pidgin.fakes.FakeDraftRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeLetterRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeProfileRepository
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.runTest

class SealLetterUseCaseTest {
    private val drafts = FakeDraftRepository()
    private val letters = FakeLetterRepository()
    private val profiles = FakeProfileRepository()
    private val seal =
        SealLetterUseCase(drafts, letters, profiles, PlanFlightUseCase(TestData.clock()))

    private val writtenAt = TestData.now.minus(2.days)

    private fun givenDraft(body: String) {
        drafts.drafts["draft"] =
            Draft("draft", body, createdAt = writtenAt, updatedAt = TestData.now)
    }

    @Test
    fun sealingSendsTheLetterAndDeletesTheDraft() = runTest {
        givenDraft("  Dear Min-ji, Seoul feels far this month.  ")
        val recipient = Recipient.Person("Min-ji Park", TestData.seoul, handle = "minji")

        val letter = seal("draft", recipient, DeliveryTiming.PigeonSpeed)

        assertEquals(listOf(letter to TestData.profile), letters.sent)
        assertNull(drafts.drafts["draft"])
        assertEquals(LetterDirection.SENT, letter.direction)
        assertEquals("Min-ji Park", letter.correspondentName)
        assertEquals("minji", letter.correspondentHandle)
        assertEquals("Dear Min-ji, Seoul feels far this month.", letter.body)
        assertEquals(TestData.waterloo, letter.origin)
        assertEquals(TestData.seoul, letter.destination)
        assertEquals(writtenAt, letter.writtenAt)
        assertEquals(TestData.now, letter.sentAt)
        assertTrue(letter.arrivesAt > TestData.now + 5.days)
    }

    @Test
    fun aLetterToYourselfFliesHome() = runTest {
        givenDraft("By the time this lands, I hope...")

        val letter = seal("draft", Recipient.Self, DeliveryTiming.StraightAway)

        assertTrue(letter.toSelf)
        assertTrue(letter.isIncoming)
        assertEquals(TestData.waterloo, letter.destination)
        assertEquals(TestData.profile.displayName, letter.correspondentName)
        assertNull(letter.correspondentHandle)
    }

    @Test
    fun aBlankPigeonIDIsTreatedAsNone() = runTest {
        givenDraft("Hello")

        val letter =
            seal(
                "draft",
                Recipient.Person("Mum", TestData.halifax, handle = "  "),
                DeliveryTiming.PigeonSpeed
            )

        assertNull(letter.correspondentHandle)
    }

    @Test
    fun anEmptyLetterCannotBeSealed() = runTest {
        givenDraft("   ")

        assertFailsWith<IllegalArgumentException> {
            seal("draft", Recipient.Self, DeliveryTiming.PigeonSpeed)
        }
        assertTrue(letters.sent.isEmpty())
        assertEquals("   ", drafts.drafts["draft"]?.body)
    }

    @Test
    fun sealingNeedsAProfile() = runTest {
        givenDraft("Hello")
        profiles.profile.value = null

        assertFailsWith<IllegalStateException> {
            seal("draft", Recipient.Self, DeliveryTiming.PigeonSpeed)
        }
    }

    @Test
    fun aMissingDraftCannotBeSealed() = runTest {
        assertFailsWith<IllegalStateException> {
            seal("nope", Recipient.Self, DeliveryTiming.PigeonSpeed)
        }
    }
}
