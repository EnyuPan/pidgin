package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.letter.Place

data class Profile(
    val id: String,
    val handle: String,
    val displayName: String,
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val homeCity: Place? = null
)

interface ProfileRepository {
    // Returns null when the user has signed up but not created a profile yet.
    suspend fun getProfile(id: String): Profile?
    suspend fun findByHandle(handle: String): Profile?

    /** Profiles whose handle starts with [handlePrefix], ordered by handle. */
    suspend fun searchByHandle(handlePrefix: String, limit: Int): List<Profile>
    suspend fun createProfile(profile: Profile): Profile
    suspend fun updateProfile(profile: Profile): Profile
}
