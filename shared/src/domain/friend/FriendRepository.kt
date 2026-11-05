package ca.uwaterloo.cs346.pidgin.domain.friend

import ca.uwaterloo.cs346.pidgin.domain.profile.Profile

interface FriendRepository {
    suspend fun getFriends(profileId: String): List<Profile>
    suspend fun getPendingRequests(profileId: String): List<FriendRequest>
    suspend fun createFriendRequest(requesterId: String, recipientId: String)
    suspend fun respondToRequest(requestId: String, response: FriendRequestResponse)
    suspend fun removeFriend(profileId: String, friendId: String)
    suspend fun withdrawFriendRequest(requesterId: String, requestId: String)
}

data class FriendRequest(val id: String, val otherProfile: Profile, val sentByMe: Boolean)

enum class FriendRequestResponse {
    Accept,
    Decline
}
