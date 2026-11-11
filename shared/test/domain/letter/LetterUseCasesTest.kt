package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class LetterUseCasesTest {
    private val now = Instant.parse("2026-10-22T12:00:00Z")
    private val sender = Profile("sender-id", "sender", "Sender")
    private val recipient = Profile("recipient-id", "recipient", "Recipient")
    private var savedLetter: Letter? = null
    private var markedRead: Triple<String, String, Instant>? = null

    private val profiles = ProfileUseCases(
        object : ProfileRepository {
            override suspend fun getProfile(id: String) = sender.takeIf { it.id == id }
            override suspend fun findByHandle(handle: String) =
                listOf(sender, recipient).find { it.handle == handle }
            override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                listOf(sender, recipient).filter { it.handle.startsWith(handlePrefix) }.take(limit)
            override suspend fun createProfile(profile: Profile) = profile
            override suspend fun updateProfile(profile: Profile) = profile
        },
        object : AuthRepository {
            override val user = MutableStateFlow<AuthUser?>(AuthUser(sender.id, "sender@example.com"))
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )

    private val useCases = LetterUseCases(
        letters = object : LetterRepository {
            override suspend fun send(letter: Letter) =
                letter.copy(id = "saved-letter").also { savedLetter = it }

            override suspend fun sentBy(profileId: String) = listOfNotNull(savedLetter)
            override suspend fun receivedBy(profileId: String, now: Instant) = emptyList<Letter>()
            override suspend fun markRead(letterId: String, profileId: String, readAt: Instant) {
                markedRead = Triple(letterId, profileId, readAt)
            }
        },
        profiles = profiles,
        clock = LetterClock { now }
    )

    @Test
    fun `send resolves recipient and plans a minimum pigeon flight`() = runTest {
        val result = useCases.send(
            recipientHandle = " @RECIPIENT ",
            body = "  Dear friend  ",
            origin = letterPlaces[0],
            destination = letterPlaces[0]
        )

        assertEquals("saved-letter", result.id)
        assertEquals(sender.id, result.senderId)
        assertEquals(recipient.id, result.recipientId)
        assertEquals("Dear friend", result.body)
        assertEquals(now, result.sentAt)
        assertEquals(now + 1.hours, result.arrivesAt)
        assertEquals(0.0, result.distanceKm)
    }

    @Test
    fun `send rejects blank body`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.send("recipient", "   ", letterPlaces[0], letterPlaces[1])
        }
    }

    @Test
    fun `send allows a letter to yourself`() = runTest {
        val result = useCases.send(
            recipientHandle = "sender",
            body = "A note to myself",
            origin = letterPlaces[0],
            destination = letterPlaces[1]
        )

        assertEquals(sender.id, result.senderId)
        assertEquals(sender.id, result.recipientId)
        assertEquals(sender.handle, result.recipientHandle)
        assertEquals("A note to myself", result.body)
    }

    @Test
    fun `mark read records current profile and time`() = runTest {
        val readAt = useCases.markRead("letter-id")

        assertEquals(now, readAt)
        assertEquals(Triple("letter-id", sender.id, now), markedRead)
    }

    @Test
    fun `mark read rejects blank letter id`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.markRead(" ")
        }
    }
}
