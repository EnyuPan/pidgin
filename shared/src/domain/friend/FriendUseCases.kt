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
}
