package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.letter.placeById
import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import ca.uwaterloo.cs346.pidgin.domain.sky.LocationSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
    fun `interests are validated on create and update`() = runTest {
        val interests = listOf("Painting", "Books", "Hiking")
        assertEquals(interests, profiles.createProfile("valid", "Name", "", interests).interests)
        assertEquals(
            emptyList(),
            profiles.updateProfile("valid", "Name", "", emptyList()).interests
        )
        val invalid = listOf(listOf("Painting", "Painting"), listOf("Unknown"), interests + "Music")
        for (selection in invalid) {
            assertFailsWith<IllegalArgumentException> {
                profiles.createProfile("valid", "Name", "", selection)
            }
            assertFailsWith<IllegalArgumentException> {
                profiles.updateProfile("valid", "Name", "", selection)
            }
        }
        assertEquals(2, saved.size)
    }

    @Test
    fun `update defaults interests to empty`() = runTest {
        saved += Profile("user-123", "valid", "Name", interests = listOf("Music"))
        assertEquals(emptyList(), profiles.updateProfile("valid", "New name", "").interests)
    }

    @Test
    fun `create stores a known home city`() = runTest {
        val profile = profiles.createProfile("pidgin_fan", "Name", "", homeCityId = "waterloo")
        assertEquals(placeById("waterloo"), profile.homeCity)
    }

    @Test
    fun `blank home city id means no city`() = runTest {
        assertNull(profiles.createProfile("pidgin_fan", "Name", "", homeCityId = "  ").homeCity)
        assertNull(profiles.updateProfile("pidgin_fan", "Name", "", homeCityId = null).homeCity)
    }

    @Test
    fun `nearest home city is the listed city closest to the device`() = runTest {
        val located = ProfileUseCases(
            repository = object : ProfileRepository {
                override suspend fun getProfile(id: String): Profile? = null
                override suspend fun findByHandle(handle: String): Profile? = null
                override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                    emptyList<Profile>()
                override suspend fun createProfile(profile: Profile) = profile
                override suspend fun updateProfile(profile: Profile) = profile
            },
            auth = object : AuthRepository {
                override val user = signedInUser
                override suspend fun signIn(email: String, password: String) = Unit
                override suspend fun signUp(email: String, password: String) = Unit
                override suspend fun signOut() = Unit
            },
            locations = LocationSource { Coordinates(43.4516, -80.4925) }
        )
        assertEquals(placeById("waterloo"), located.nearestHomeCity())
        assertTrue(located.canLocateHomeCity)
    }

    @Test
    fun `nearest home city is null when the device can't say`() = runTest {
        assertNull(profiles.nearestHomeCity())
        assertFalse(profiles.canLocateHomeCity)
    }

    @Test
    fun `reject unknown home city`() = runTest {
        val error = assertFailsWith<IllegalArgumentException> {
            profiles.createProfile("pidgin_fan", "Name", "", homeCityId = "atlantis")
        }
        assertEquals("Choose a city from the list.", error.message)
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
