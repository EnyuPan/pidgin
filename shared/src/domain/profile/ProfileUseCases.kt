package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository

class ProfileUseCases(private val repository: ProfileRepository, private val auth: AuthRepository) {
    suspend fun myProfile(): Profile? = repository.getProfile(currentUserId())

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
        interests: List<String> = emptyList()
    ): Profile = repository.createProfile(validated(handle, displayName, bio, interests))

    suspend fun updateProfile(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String> = emptyList()
    ): Profile = repository.updateProfile(validated(handle, displayName, bio, interests))

    private fun validated(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String>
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
        return Profile(currentUserId(), cleanHandle, cleanName, cleanBio, interests.toList())
    }

    private fun currentUserId() = checkNotNull(auth.user.value?.id) { "Sign in first." }

    companion object {
        const val MAX_BIO_LENGTH = 160
        const val MAX_SEARCH_RESULTS = 8
        private val HANDLE_PATTERN = Regex("^[a-z0-9_]{3,30}$")
    }
}
