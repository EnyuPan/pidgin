package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class ProfileUseCasesTest {
    private val signedInUser = MutableStateFlow<AuthUser?>(AuthUser("user-123", "a@b.com"))
    private val saved = mutableListOf<Profile>()
    private val searchedPrefixes = mutableListOf<String>()

    private val profiles = ProfileUseCases(
        object : ProfileRepository {
            override suspend fun getProfile(id: String): Profile? = saved.find { it.id == id }
            override suspend fun findByHandle(handle: String): Profile? =
                saved.find { it.handle == handle }
            override suspend fun searchByHandle(handlePrefix: String, limit: Int): List<Profile> {
                searchedPrefixes += handlePrefix
                return saved.filter { it.handle.startsWith(handlePrefix) }.take(limit)
            }
            override suspend fun createProfile(profile: Profile) = profile.also { saved += it }
            override suspend fun updateProfile(profile: Profile) = profile.also { saved += it }
        },
        object : AuthRepository {
            override val user = signedInUser
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )

    @Test
    fun `create normalizes handle and uses signed in id`() = runTest {
        val profile = profiles.createProfile("  @Pidgin_Fan ", "  Priyanshi ", " Hi! ")
        assertEquals(Profile("user-123", "pidgin_fan", "Priyanshi", "Hi!"), profile)
    }

    @Test
    fun `reject handle with invalid characters`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            profiles.createProfile("bad-handle", "Name", "")
        }
        assertEquals(emptyList(), saved)
    }

    @Test
    fun `reject bio that is too long`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            profiles.createProfile("valid", "Name", "a".repeat(161))
        }
    }

    @Test
    fun `reject handle that is too short`() = runTest {
        assertFailsWith<IllegalArgumentException> { profiles.updateProfile("ab", "Name", "") }
    }

    @Test
    fun `reject blank display name`() = runTest {
        assertFailsWith<IllegalArgumentException> { profiles.createProfile("valid", "   ", "") }
    }

    @Test
    fun `require sign in`() = runTest {
        signedInUser.value = null
        assertFailsWith<IllegalStateException> { profiles.myProfile() }
    }

    @Test
    fun `search cleans the typed username before matching`() = runTest {
        saved += Profile("pid-1", "pidgin", "Pidgin")
        saved += Profile("pid-2", "pidgin_dev", "Pidgin Dev")

        val matches = profiles.searchByHandle(" @PID ")

        assertEquals(listOf("pidgin", "pidgin_dev"), matches.map { it.handle })
        assertEquals(listOf("pid"), searchedPrefixes)
    }

    @Test
    fun `search skips the network for blank or impossible usernames`() = runTest {
        assertEquals(emptyList(), profiles.searchByHandle("   "))
        assertEquals(emptyList(), profiles.searchByHandle("no spaces"))
        assertEquals(emptyList(), profiles.searchByHandle("bad-handle"))
        assertEquals(emptyList(), searchedPrefixes)
    }
}
