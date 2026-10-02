package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.PlaceRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.Flow

class ObserveProfileUseCase(private val profiles: ProfileRepository) {
    operator fun invoke(): Flow<Profile?> = profiles.observeProfile()
}

/** Validates and saves the user's dovecote. */
class SaveProfileUseCase(private val profiles: ProfileRepository) {
    suspend operator fun invoke(profile: Profile) {
        require(profile.displayName.isNotBlank()) { "Tell us what to call you." }
        val handle = normalizeHandle(profile.handle)
        require(HANDLE_PATTERN.matches(handle)) {
            "Pigeon IDs are 3 to 20 letters, numbers, dots, dashes or underscores."
        }
        profiles.save(
            profile.copy(
                displayName = profile.displayName.trim(),
                handle = handle,
                bio = profile.bio.trim(),
                mood = profile.mood.trim(),
                interests = profile.interests.map { it.trim() }.filter { it.isNotEmpty() }
            )
        )
    }

    companion object {
        private val HANDLE_PATTERN = Regex("^[a-z0-9._-]{3,20}$")

        fun normalizeHandle(handle: String): String = handle.trim().removePrefix("@").lowercase()
    }
}

class GetPlacesUseCase(private val places: PlaceRepository) {
    suspend operator fun invoke(): List<Place> = places.places()
}

class GetTemplatesUseCase(private val templates: TemplateRepository) {
    suspend operator fun invoke(): List<LetterTemplate> = templates.templates()
}
