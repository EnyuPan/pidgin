package ca.uwaterloo.cs346.pidgin.domain.profile

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository

class ProfileUseCases(private val repository: ProfileRepository, private val auth: AuthRepository) {
    suspend fun myProfile(): Profile? = repository.getProfile(currentUserId())

    suspend fun findByHandle(handle: String): Profile? {
        val cleanHandle = handle.trim().removePrefix("@").lowercase()
        require(cleanHandle.isNotEmpty()) { "Enter a username." }
        return repository.findByHandle(cleanHandle)
    }

    suspend fun createProfile(handle: String, displayName: String, bio: String): Profile =
        repository.createProfile(validated(handle, displayName, bio))

    suspend fun updateProfile(handle: String, displayName: String, bio: String): Profile =
        repository.updateProfile(validated(handle, displayName, bio))

    private fun validated(handle: String, displayName: String, bio: String): Profile {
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
        return Profile(currentUserId(), cleanHandle, cleanName, cleanBio)
    }

    private fun currentUserId() = checkNotNull(auth.user.value?.id) { "Sign in first." }

    companion object {
        const val MAX_BIO_LENGTH = 160
        private val HANDLE_PATTERN = Regex("^[a-z0-9_]{3,30}$")
    }
}
