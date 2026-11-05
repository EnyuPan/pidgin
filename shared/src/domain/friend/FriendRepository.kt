package ca.uwaterloo.cs346.pidgin.domain.friend

import ca.uwaterloo.cs346.pidgin.domain.profile.Profile

interface FriendRepository {
    suspend fun getFriends(profileId: String): List<Profile>
    suspend fun createFriendRequest(requesterId: String, recipientId: String)
}
