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
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String): List<Profile> {
                    requestedProfileId = profileId
                    return listOf(friend)
                }
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(profile = Profile("user-123", "myself", "Me"))
        )

        assertEquals(listOf(friend), useCases.listFriends())
        assertEquals("user-123", requestedProfileId)
    }

    @Test
    fun `list friends requires a profile`() = runTest {
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(profile = null)
        )

        val error = assertFailsWith<IllegalStateException> { useCases.listFriends() }
        assertEquals("Set up your dovecote first.", error.message)
    }

    @Test
    fun `send request resolves username and uses current profile`() = runTest {
        var savedRequest: Pair<String, String>? = null
        val requester = Profile("user-123", "myself", "Me")
        val recipient = Profile("friend-123", "pigeon", "Pigeon")
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) {
                    savedRequest = requesterId to recipientId
                }
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(requester, recipient)
        )

        assertEquals(recipient, useCases.sendRequestByHandle(" @Pigeon "))
        assertEquals("user-123" to "friend-123", savedRequest)
    }

    @Test
    fun `send request rejects unknown username`() = runTest {
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(Profile("user-123", "myself", "Me"))
        )

        val error = assertFailsWith<IllegalStateException> {
            useCases.sendRequestByHandle("unknown")
        }
        assertEquals("No Pidgin user has that username.", error.message)
    }

    @Test
    fun `send request rejects self`() = runTest {
        val me = Profile("user-123", "myself", "Me")
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(me, me)
        )

        val error = assertFailsWith<IllegalArgumentException> {
            useCases.sendRequestByHandle("myself")
        }
        assertEquals("You cannot send a friend request to yourself.", error.message)
    }

    @Test
    fun `list pending requests uses current profile`() = runTest {
        var requestedProfileId: String? = null
        val request = FriendRequest(
            id = "request-123",
            otherProfile = Profile("friend-123", "pigeon", "Pigeon"),
            sentByMe = false
        )
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String): List<FriendRequest> {
                    requestedProfileId = profileId
                    return listOf(request)
                }
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
            },
            profileUseCases(Profile("user-123", "myself", "Me"))
        )

        assertEquals(listOf(request), useCases.listPendingRequests())
        assertEquals("user-123", requestedProfileId)
    }

    @Test
    fun `only received requests can be responded to`() = runTest {
        var respondedRequest: String? = null
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) {
                    respondedRequest = requestId
                }
            },
            profileUseCases(Profile("user-123", "myself", "Me"))
        )

        useCases.respondToRequest(
            FriendRequest("received", Profile("friend", "friend", "Friend"), sentByMe = false),
            FriendRequestResponse.Accept
        )
        assertEquals("received", respondedRequest)

        assertFailsWith<IllegalArgumentException> {
            useCases.respondToRequest(
                FriendRequest("sent", Profile("friend", "friend", "Friend"), sentByMe = true),
                FriendRequestResponse.Decline
            )
        }
    }

    @Test
    fun `remove friend uses signed in profile and selected friend`() = runTest {
        var removedFriend: Pair<String, String>? = null
        val friend = Profile("friend", "friend", "Friend")
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
                override suspend fun removeFriend(profileId: String, friendId: String) {
                    removedFriend = profileId to friendId
                }
            },
            profileUseCases(Profile("user", "myself", "Me"))
        )

        useCases.removeFriend(friend)

        assertEquals("user" to "friend", removedFriend)
        assertFailsWith<IllegalArgumentException> {
            useCases.removeFriend(Profile("user", "myself", "Me"))
        }
    }

    @Test
    fun `only sent requests can be withdrawn`() = runTest {
        var withdrawn: Pair<String, String>? = null
        val useCases = FriendUseCases(
            object : StubFriendRepository() {
                override suspend fun getFriends(profileId: String) = emptyList<Profile>()
                override suspend fun getPendingRequests(profileId: String) =
                    emptyList<FriendRequest>()
                override suspend fun createFriendRequest(requesterId: String, recipientId: String) =
                    Unit
                override suspend fun respondToRequest(
                    requestId: String,
                    response: FriendRequestResponse
                ) = Unit
                override suspend fun withdrawFriendRequest(requesterId: String, requestId: String) {
                    withdrawn = requesterId to requestId
                }
            },
            profileUseCases(Profile("user", "myself", "Me"))
        )

        useCases.withdrawRequest(
            FriendRequest("sent", Profile("friend", "friend", "Friend"), sentByMe = true)
        )
        assertEquals("user" to "sent", withdrawn)
        assertFailsWith<IllegalArgumentException> {
            useCases.withdrawRequest(
                FriendRequest("received", Profile("friend", "friend", "Friend"), sentByMe = false)
            )
        }
    }

    private fun profileUseCases(profile: Profile?, handleProfile: Profile? = null) =
        ProfileUseCases(
            object : ProfileRepository {
                override suspend fun getProfile(id: String) = profile
                override suspend fun findByHandle(handle: String) =
                    handleProfile?.takeIf { it.handle == handle }
                override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                    listOfNotNull(handleProfile?.takeIf { it.handle.startsWith(handlePrefix) })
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

    private abstract class StubFriendRepository : FriendRepository {
        override suspend fun removeFriend(profileId: String, friendId: String) = Unit
        override suspend fun withdrawFriendRequest(requesterId: String, requestId: String) = Unit
    }
}
