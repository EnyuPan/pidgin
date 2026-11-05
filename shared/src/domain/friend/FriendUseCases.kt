package ca.uwaterloo.cs346.pidgin.domain.friend

import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases

class FriendUseCases(
    private val friends: FriendRepository,
    private val profiles: ProfileUseCases
) {
    suspend fun listFriends(): List<Profile> {
        val profile = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        return friends.getFriends(profile.id)
    }

    suspend fun sendRequest(recipient: Profile) {
        val requester = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        require(requester.id != recipient.id) { "You cannot send a friend request to yourself." }
        friends.createFriendRequest(requester.id, recipient.id)
    }

    suspend fun sendRequestByHandle(handle: String): Profile {
        val recipient = checkNotNull(profiles.findByHandle(handle)) {
            "No Pidgin user has that username."
        }
        sendRequest(recipient)
        return recipient
    }
}
