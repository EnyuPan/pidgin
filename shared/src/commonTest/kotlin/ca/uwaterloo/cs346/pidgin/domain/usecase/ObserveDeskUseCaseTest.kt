package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.fakes.FakeLetterRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeProfileRepository
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveDeskUseCaseTest {
    private val now = TestData.now

    @Test
    fun sortsLettersIntoInFlightAndReceived() = runTest {
        val flyingSoon = TestData.letter(id = "soon", arrivesAt = now.plus(5.hours))
        val flyingLater = TestData.letter(id = "later", arrivesAt = now.plus(4.days))
        val deliveredToOthers = TestData.letter(
            id = "delivered",
            arrivesAt = now.minus(1.days)
        )
        val receivedOld = TestData.letter(
            id = "old",
            direction = LetterDirection.RECEIVED,
            arrivesAt = now.minus(6.days)
        )
        val receivedNew = TestData.letter(
            id = "new",
            direction = LetterDirection.RECEIVED,
            arrivesAt = now.minus(2.hours)
        )
        val selfLanded = TestData.letter(
            id = "self-landed",
            toSelf = true,
            arrivesAt = now.minus(2.days)
        )
        val selfFlying = TestData.letter(
            id = "self-flying",
            toSelf = true,
            arrivesAt = now.plus(365.days)
        )
        val letters = FakeLetterRepository(
            listOf(
                flyingLater,
                receivedOld,
                deliveredToOthers,
                selfFlying,
                flyingSoon,
                receivedNew,
                selfLanded
            )
        )

        val desk = ObserveDeskUseCase(
            letters,
            FakeProfileRepository(),
            TestData.clock()
        ).invoke().first()

        assertEquals(listOf("soon", "later", "self-flying"), desk.inFlight.map { it.id })
        assertEquals(listOf("new", "self-landed", "old"), desk.received.map { it.id })
        assertEquals(TestData.profile, desk.profile)
        assertEquals(now, desk.now)
    }

    @Test
    fun aLetterCountsAsLandedAtTheExactArrivalTime() = runTest {
        val letters = FakeLetterRepository(
            listOf(
                TestData.letter(id = "now", direction = LetterDirection.RECEIVED, arrivesAt = now)
            )
        )

        val desk = ObserveDeskUseCase(
            letters,
            FakeProfileRepository(),
            TestData.clock()
        ).invoke().first()

        assertEquals(listOf("now"), desk.received.map { it.id })
    }
}
