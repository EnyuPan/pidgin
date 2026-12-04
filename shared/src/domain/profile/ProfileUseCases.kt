package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.placeById
import ca.uwaterloo.cs346.pidgin.domain.sky.ApproximatePlaces
import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import ca.uwaterloo.cs346.pidgin.domain.sky.LocationSource

class ProfileUseCases(
    private val repository: ProfileRepository,
    private val auth: AuthRepository,
    // Defaults to "can't tell" so platforms and tests without a location service still work.
    private val locations: LocationSource = NoLocation
) {
    suspend fun myProfile(): Profile? = repository.getProfile(currentUserId())

    /**
     * The built-in city closest to where the device roughly is, or null when the device
     * can't or won't say. Only the city is kept, never the position itself.
     */

    /** Whether this device can say where it is at all; false on desktop. */
    val canLocateHomeCity: Boolean get() = locations.canLocate

    suspend fun nearestHomeCity(): Place? =
        locations.approximate()?.let { ApproximatePlaces.nearestCity(it) }

    suspend fun findByHandle(handle: String): Profile? {
        val cleanHandle = handle.trim().removePrefix("@").lowercase()
        require(cleanHandle.isNotEmpty()) { "Enter a username." }
        return repository.findByHandle(cleanHandle)
    }

    /**
     * Pidgin users whose username starts with what was typed so far. Characters that can
     * never appear in a handle mean no user can match, so the search skips the network.
     */
    suspend fun searchByHandle(query: String): List<Profile> {
        val cleanPrefix = query.trim().removePrefix("@").lowercase()
        if (cleanPrefix.isEmpty()) return emptyList()
        if (!cleanPrefix.all { it in 'a'..'z' || it in '0'..'9' || it == '_' }) return emptyList()
        return repository.searchByHandle(cleanPrefix, MAX_SEARCH_RESULTS)
    }

    suspend fun createProfile(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String> = emptyList(),
        homeCityId: String? = null
    ): Profile =
        repository.createProfile(validated(handle, displayName, bio, interests, homeCityId))

    suspend fun updateProfile(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String> = emptyList(),
        homeCityId: String? = null
    ): Profile =
        repository.updateProfile(validated(handle, displayName, bio, interests, homeCityId))

    private fun validated(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String>,
        homeCityId: String?
    ): Profile {
        // Mirrors the checks on public.profiles so users get a clear message early.
        val cleanHandle = handle.trim().removePrefix("@").lowercase()
        val cleanName = displayName.trim()
        val cleanBio = bio.trim()
        require(HANDLE_PATTERN.matches(cleanHandle)) {
            "Usernames must be 3-30 characters: letters, numbers, or underscores."
        }
        require(cleanName.isNotEmpty()) { "Enter your name." }
        require(cleanBio.length <= MAX_BIO_LENGTH) {
            "Bios must be $MAX_BIO_LENGTH characters or fewer."
        }
        require(interests.size <= ProfileInterests.MAX_INTERESTS) { "Choose at most 3 interests." }
        require(interests.distinct().size == interests.size) {
            "Interests must not contain duplicates."
        }
        require(interests.all { it in ProfileInterests.all }) { "Choose only available interests." }
        // A blank id means "no city"; anything else must be a city from the built-in list.
        val cleanCityId = homeCityId?.trim()?.takeIf { it.isNotEmpty() }
        val homeCity = cleanCityId?.let {
            requireNotNull(placeById(it)) { "Choose a city from the list." }
        }
        return Profile(
            currentUserId(),
            cleanHandle,
            cleanName,
            cleanBio,
            interests.toList(),
            homeCity
        )
    }

    private fun currentUserId() = checkNotNull(auth.user.value?.id) { "Sign in first." }

    companion object {
        const val MAX_BIO_LENGTH = 160
        const val MAX_SEARCH_RESULTS = 8
        private val HANDLE_PATTERN = Regex("^[a-z0-9_]{3,30}$")
    }
}

/** Stands in where there is no location service: it never knows where the device is. */
private object NoLocation : LocationSource {
    override suspend fun approximate(): Coordinates? = null
    override val canLocate: Boolean get() = false
}
