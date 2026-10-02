package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.GreatCircle
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.fakes.FakeDraftRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeLetterRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeProfileRepository
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SaveProfileUseCaseTest {
    private val profiles = FakeProfileRepository(initial = null)
    private val save = SaveProfileUseCase(profiles)

    @Test
    fun cleansUpTheProfileBeforeSaving() = runTest {
        save(
            TestData.profile.copy(
                displayName = "  Lacia ",
                handle = " @Lacia.M ",
                interests = listOf(" cities", "", "cooking ")
            )
        )

        val saved = profiles.profile.value!!
        assertEquals("Lacia", saved.displayName)
        assertEquals("lacia.m", saved.handle)
        assertEquals(listOf("cities", "cooking"), saved.interests)
    }

    @Test
    fun rejectsABlankName() = runTest {
        assertFailsWith<IllegalArgumentException> { save(TestData.profile.copy(displayName = " ")) }
    }

    @Test
    fun rejectsPigeonIDsWithSpacesOrThatAreTooShort() = runTest {
        assertFailsWith<IllegalArgumentException> { save(TestData.profile.copy(handle = "la cia")) }
        assertFailsWith<IllegalArgumentException> { save(TestData.profile.copy(handle = "la")) }
    }
}

class LetterUseCasesTest {
    @Test
    fun openingALetterRecordsWhenButOnlyTheFirstTime() = runTest {
        val letters =
            FakeLetterRepository(listOf(TestData.letter(direction = LetterDirection.RECEIVED)))
        val open = OpenLetterUseCase(letters, TestData.clock())

        open(letters.letters.value.single())
        val firstOpen = letters.letters.value.single()
        open(firstOpen)

        assertEquals(TestData.now, firstOpen.openedAt)
        assertEquals(TestData.now, letters.letters.value.single().openedAt)
    }

    @Test
    fun startingADraftFromATemplateBeginsWithItsFirstLine() = runTest {
        val drafts = FakeDraftRepository()

        val id = StartDraftUseCase(
            drafts,
            TestData.clock()
        ).invoke("Another year of you, which I count as luck.")

        val draft = drafts.drafts.getValue(id)
        assertEquals("Another year of you, which I count as luck.", draft.body)
        assertEquals(TestData.now, draft.createdAt)
    }

    @Test
    fun syncDoesNothingBeforeAProfileExists() = runTest {
        val letters = FakeLetterRepository()

        SyncMailUseCase(letters, FakeProfileRepository(initial = null), TestData.clock()).invoke()

        assertEquals(0, letters.syncCalls)
    }

    @Test
    fun dovecoteCountsSentReceivedAndWaitingLetters() = runTest {
        val now = TestData.now
        val letters = FakeLetterRepository(
            listOf(
                TestData.letter(id = "a"),
                TestData.letter(id = "b", arrivesAt = now.minus(1.days)),
                TestData.letter(
                    id = "c",
                    direction = LetterDirection.RECEIVED,
                    arrivesAt = now.minus(1.days)
                ),
                TestData.letter(
                    id = "d",
                    toSelf = true,
                    arrivesAt = now.plus(400.days)
                ),
                TestData.letter(id = "e", toSelf = true, arrivesAt = now.minus(3.days))
            )
        )

        val dovecote = ObserveDovecoteUseCase(
            letters,
            FakeProfileRepository(),
            TestData.clock()
        ).invoke().first()

        assertEquals(2, dovecote.lettersSent)
        assertEquals(2, dovecote.lettersReceived)
        assertEquals(1, dovecote.waitingForFutureYou)
    }

    @Test
    fun skyShowsEachPigeonPartwayAlongItsRoute() = runTest {
        val letter = TestData.letter(
            sentAt = TestData.now.minus(1.days),
            arrivesAt = TestData.now.plus(1.days)
        )

        val flight = ObserveSkyUseCase(
            FakeLetterRepository(listOf(letter)),
            TestData.clock()
        ).invoke().first().single()

        assertEquals(0.5, flight.progress, 0.001)
        val origin = TestData.waterloo
        val here = origin.copy(latitude = flight.latitude, longitude = flight.longitude)
        val total = GreatCircle.distanceKm(origin, TestData.seoul)
        assertEquals(total / 2, GreatCircle.distanceKm(origin, here), 1.0)
        assertTrue(flight.latitude > 60, "the great circle to Seoul passes near the Arctic")
    }
}
