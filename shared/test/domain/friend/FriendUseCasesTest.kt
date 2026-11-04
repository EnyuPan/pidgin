package ca.uwaterloo.cs346.pidgin.domain.friend

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class FriendUseCasesTest {
    private val signedInUser = MutableStateFlow<AuthUser?>(AuthUser("user-123", "a@b.com"))

    @Test
    fun `list friends requests relationships for signed in profile`() = runTest {
        var requestedProfileId: String? = null
        val friend = Profile("friend-123", "pigeon", "Pigeon")
        val useCases = FriendUseCases(
            object : FriendRepository {
                override suspend fun getFriends(profileId: String): List<Profile> {
                    requestedProfileId = profileId
                    return listOf(friend)
                }
            },
            profileUseCases(profile = Profile("user-123", "myself", "Me"))
        )

        assertEquals(listOf(friend), useCases.listFriends())
        assertEquals("user-123", requestedProfileId)
    }

    @Test
    fun `list friends requires a profile`() = runTest {
        val useCases = FriendUseCases(
            object : FriendRepository {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
            },
            profileUseCases(profile = null)
        )

        val error = assertFailsWith<IllegalStateException> { useCases.listFriends() }
        assertEquals("Set up your dovecote first.", error.message)
    }

    private fun profileUseCases(profile: Profile?) = ProfileUseCases(
        object : ProfileRepository {
            override suspend fun getProfile(id: String) = profile
            override suspend fun findByHandle(handle: String) = null
            override suspend fun createProfile(profile: Profile) = profile
            override suspend fun updateProfile(profile: Profile) = profile
        },
        object : AuthRepository {
            override val user = signedInUser
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )
}
