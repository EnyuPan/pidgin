package ca.uwaterloo.cs346.pidgin.ui.letter

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.letter.Landing
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterUseCases
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.letter.pigeonFlightTime
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LetterViewModelTest {
    private val sentAt = Instant.parse("2026-10-22T12:00:00Z")
    private var now = sentAt
    private val sender = Profile("sender-id", "sender", "Sender")
    private val origin = letterPlaces[0]
    private val destination = letterPlaces[1]

    private val sentLetters = mutableListOf<Letter>()

    private val useCases = LetterUseCases(
        letters = object : LetterRepository {
            override suspend fun send(letter: Letter) = letter
            override suspend fun sentBy(profileId: String) = sentLetters.toList()
            override suspend fun receivedBy(profileId: String, now: Instant) = emptyList<Letter>()
            override suspend fun markRead(letterId: String, profileId: String, readAt: Instant) =
                Unit
        },
        profiles = ProfileUseCases(
            object : ProfileRepository {
                override suspend fun getProfile(id: String) = sender.takeIf { it.id == id }
                override suspend fun findByHandle(handle: String) = sender
                override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                    listOf(sender)
                override suspend fun createProfile(profile: Profile) = profile
                override suspend fun updateProfile(profile: Profile) = profile
            },
            object : AuthRepository {
                override val user =
                    MutableStateFlow<AuthUser?>(AuthUser(sender.id, "sender@example.com"))
                override suspend fun signIn(email: String, password: String) = Unit
                override suspend fun signUp(email: String, password: String) = Unit
                override suspend fun signOut() = Unit
            }
        ),
        clock = LetterClock { now }
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun letter(id: String, landing: Landing): Letter {
        val flight = pigeonFlightTime(origin, destination)
        return Letter(
            id = id,
            senderId = sender.id,
            senderName = "Sender",
            senderHandle = "sender",
            recipientId = "recipient-id",
            recipientName = "Recipient",
            recipientHandle = "recipient",
            body = "Hello",
            writtenAt = sentAt,
            sentAt = sentAt,
            arrivesAt = sentAt + maxOf(flight, landing.wait ?: flight),
            origin = origin,
            destination = destination,
            distanceKm = 0.0
        )
    }

    @Test
    fun `a letter held back to land later waits to land once the pigeon is home`() {
        sentLetters += letter("scheduled", Landing.NextYear)
        now = sentAt + 2.hours

        val state = LetterViewModel(useCases).state.value

        assertEquals(emptyList(), state.inFlight.map { it.id })
        assertEquals(listOf("scheduled"), state.waitingToLand.map { it.id })
        assertEquals(LetterUseCases.MAX_IN_FLIGHT_PIGEONS, state.remainingPigeons)
    }

    @Test
    fun `a letter whose pigeon is still flying counts as in flight`() {
        sentLetters += letter("fast", Landing.PigeonSpeed)
        now = sentAt

        val state = LetterViewModel(useCases).state.value

        assertEquals(listOf("fast"), state.inFlight.map { it.id })
        assertEquals(emptyList(), state.waitingToLand.map { it.id })
        assertEquals(LetterUseCases.MAX_IN_FLIGHT_PIGEONS - 1, state.remainingPigeons)
    }

    @Test
    fun `landed letters are in neither list`() {
        sentLetters += letter("old", Landing.NextWeek)
        now = sentAt + 8.days

        val state = LetterViewModel(useCases).state.value

        assertEquals(emptyList(), state.inFlight)
        assertEquals(emptyList(), state.waitingToLand)
    }
}
