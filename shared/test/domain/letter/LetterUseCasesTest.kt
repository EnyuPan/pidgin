package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class LetterUseCasesTest {
    private val now = Instant.parse("2026-10-22T12:00:00Z")
    private val sender = Profile("sender-id", "sender", "Sender")
    private val recipient = Profile("recipient-id", "recipient", "Recipient")
    private val savedLetters = mutableListOf<Letter>()
    private var markedRead: Triple<String, String, Instant>? = null
    private val uploadedMemos = mutableListOf<Pair<String, VoiceMemo>>()
    private var memoUploadFails = false

    private val voiceMemos = object : VoiceMemoRepository {
        override suspend fun upload(ownerId: String, memo: VoiceMemo): String {
            check(!memoUploadFails) { "Could not send the voice memo." }
            uploadedMemos.add(ownerId to memo)
            return "$ownerId/memo-${uploadedMemos.size}.wav"
        }
        override suspend fun download(path: String) = ByteArray(0)
    }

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
            override val user =
                MutableStateFlow<AuthUser?>(AuthUser(sender.id, "sender@example.com"))
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )

    private val useCases = LetterUseCases(
        letters = object : LetterRepository {
            override suspend fun send(letter: Letter) =
                letter.copy(id = "saved-letter").also { savedLetters.add(it) }

            override suspend fun sentBy(profileId: String) = savedLetters.filter {
                it.senderId ==
                    profileId
            }
            override suspend fun receivedBy(profileId: String, now: Instant) = emptyList<Letter>()
            override suspend fun markRead(letterId: String, profileId: String, readAt: Instant) {
                markedRead = Triple(letterId, profileId, readAt)
            }
        },
        profiles = profiles,
        clock = LetterClock { now },
        voiceMemos = voiceMemos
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
    fun `send lands the letter at the chosen landing time`() = runTest {
        val result = useCases.send(
            "recipient",
            "Hello",
            letterPlaces[0],
            letterPlaces[1],
            landing = Landing.NextMonth
        )

        assertEquals(now + 30.days, result.arrivesAt)
    }

    @Test
    fun `send passes the stationery to the repository`() = runTest {
        val stationery = Stationery(LetterPaper.Birthday, LetterFont.Handwritten)

        useCases.send("recipient", "Happy birthday", letterPlaces[0], letterPlaces[1], stationery)

        assertEquals(stationery, savedLetters.single().stationery)
    }

    @Test
    fun `send defaults to plain stationery`() = runTest {
        useCases.send("recipient", "Hello", letterPlaces[0], letterPlaces[1])

        assertEquals(Stationery.Default, savedLetters.single().stationery)
    }

    @Test
    fun `send uploads an enclosed voice memo and points the letter at it`() = runTest {
        val memo = VoiceMemo(byteArrayOf(1, 2, 3), durationMillis = 4_200)

        useCases.send("recipient", "Listen", letterPlaces[0], letterPlaces[1], voiceMemo = memo)

        assertEquals(sender.id, uploadedMemos.single().first)
        assertEquals(
            EnclosedVoiceMemo("sender-id/memo-1.wav", 4_200),
            savedLetters.single().voiceMemo
        )
    }

    @Test
    fun `send without a voice memo uploads nothing`() = runTest {
        useCases.send("recipient", "Hello", letterPlaces[0], letterPlaces[1])

        assertTrue(uploadedMemos.isEmpty())
        assertNull(savedLetters.single().voiceMemo)
    }

    @Test
    fun `a failed memo upload sends no letter`() = runTest {
        memoUploadFails = true
        val memo = VoiceMemo(byteArrayOf(1), durationMillis = 2_000)

        assertFailsWith<IllegalStateException> {
            useCases.send("recipient", "Listen", letterPlaces[0], letterPlaces[1], voiceMemo = memo)
        }
        assertTrue(savedLetters.isEmpty())
    }

    private fun skywritingBy(author: Profile) = SkyLetter(
        id = "sky-1",
        authorId = author.id,
        authorName = author.displayName,
        authorHandle = author.handle,
        body = "The first snow came today.",
        place = letterPlaces[1],
        postedAt = now
    )

    @Test
    fun `a letter to a skywriting's author quotes that skywriting`() = runTest {
        useCases.send(
            "recipient",
            "I saw it too",
            letterPlaces[0],
            letterPlaces[1],
            inReplyTo = skywritingBy(recipient)
        )

        assertEquals(
            SkywritingQuote("sky-1", "The first snow came today.", "Toronto"),
            savedLetters.single().inReplyTo
        )
    }

    @Test
    fun `a letter readdressed to someone else is not a reply`() = runTest {
        val someoneElse = Profile("someone-else-id", "someone", "Someone")

        useCases.send(
            "recipient",
            "Hello",
            letterPlaces[0],
            letterPlaces[1],
            inReplyTo = skywritingBy(someoneElse)
        )

        assertNull(savedLetters.single().inReplyTo)
    }

    @Test
    fun `a letter to yourself does not reply to your own skywriting`() = runTest {
        useCases.send(
            "sender",
            "Note to self",
            letterPlaces[0],
            letterPlaces[0],
            inReplyTo = skywritingBy(sender)
        )

        assertNull(savedLetters.single().inReplyTo)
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

    @Test
    fun `send rejects sending when all pigeons are in flight`() = runTest {
        useCases.send("recipient", "Letter 1", letterPlaces[0], letterPlaces[0])
        useCases.send("recipient", "Letter 2", letterPlaces[0], letterPlaces[0])
        useCases.send("recipient", "Letter 3", letterPlaces[0], letterPlaces[0])

        val error = assertFailsWith<IllegalStateException> {
            useCases.send("recipient", "Letter 4", letterPlaces[0], letterPlaces[0])
        }
        assertEquals("All your pigeons are in flight. Wait for them to return.", error.message)
    }

    @Test
    fun `send succeeds when an in-flight pigeon has arrived`() = runTest {
        var currentTime = now
        val lettersList = mutableListOf<Letter>()
        val clockUseCases = LetterUseCases(
            letters = object : LetterRepository {
                override suspend fun send(letter: Letter) =
                    letter.copy(id = "letter-${lettersList.size}").also { lettersList.add(it) }
                override suspend fun sentBy(profileId: String) = lettersList.filter {
                    it.senderId ==
                        profileId
                }
                override suspend fun receivedBy(profileId: String, now: Instant) =
                    emptyList<Letter>()
                override suspend fun markRead(
                    letterId: String,
                    profileId: String,
                    readAt: Instant
                ) {}
            },
            profiles = profiles,
            clock = LetterClock { currentTime },
            voiceMemos = voiceMemos
        )

        // Send 3 letters (reaching limit)
        clockUseCases.send("recipient", "Letter 1", letterPlaces[0], letterPlaces[0])
        clockUseCases.send("recipient", "Letter 2", letterPlaces[0], letterPlaces[0])
        clockUseCases.send("recipient", "Letter 3", letterPlaces[0], letterPlaces[0])

        // Advance time past the arrival of the letters (1 hour flight time)
        currentTime = now + 2.hours

        // Sending a 4th letter now succeeds because previous 3 have landed
        val result = clockUseCases.send("recipient", "Letter 4", letterPlaces[0], letterPlaces[0])
        assertEquals("Letter 4", result.body)
    }
}
