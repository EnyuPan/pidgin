package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SkyUseCasesTest {
    private val now = Instant.parse("2026-11-11T12:00:00Z")
    private val author = Profile("author-id", "author", "Author")
    private val posted = mutableListOf<SkyLetter>()

    private val profiles = ProfileUseCases(
        object : ProfileRepository {
            override suspend fun getProfile(id: String) = author.takeIf { it.id == id }
            override suspend fun findByHandle(handle: String) =
                author.takeIf { it.handle == handle }
            override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                listOf(author).filter { it.handle.startsWith(handlePrefix) }
            override suspend fun createProfile(profile: Profile) = profile
            override suspend fun updateProfile(profile: Profile) = profile
        },
        object : AuthRepository {
            override val user =
                MutableStateFlow<AuthUser?>(AuthUser(author.id, "author@example.com"))
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )

    private val useCases = SkyUseCases(
        sky = object : SkyRepository {
            override suspend fun post(letter: SkyLetter) =
                letter.copy(id = "sky-1").also { posted += it }

            override suspend fun recent(limit: Int) = posted.take(limit).toList()
        },
        profiles = profiles,
        clock = LetterClock { now }
    )

    @Test
    fun `post signs the skywriting with the current profile and the moment`() = runTest {
        val letter = useCases.post("  Missing the sea.  ", letterPlaces.first())

        assertEquals("sky-1", letter.id)
        assertEquals(author.id, letter.authorId)
        assertEquals(author.handle, letter.authorHandle)
        assertEquals("Missing the sea.", letter.body)
        assertEquals(letterPlaces.first(), letter.place)
        assertEquals(now, letter.postedAt)
    }

    @Test
    fun `post rejects blank skywritings`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.post("   ", letterPlaces.first())
        }
        assertEquals(emptyList(), posted)
    }

    @Test
    fun `post rejects skywritings that run too long`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.post("a".repeat(SkyUseCases.MAX_BODY_LENGTH + 1), letterPlaces.first())
        }
    }

    @Test
    fun `browse returns what hangs in the sky`() = runTest {
        useCases.post("Over my city.", letterPlaces.first())

        val sky = useCases.browse()

        assertEquals(listOf("Over my city."), sky.map { it.body })
    }
}
