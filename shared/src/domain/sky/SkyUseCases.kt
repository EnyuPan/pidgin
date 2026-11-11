package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases

class SkyUseCases(
    private val sky: SkyRepository,
    private val profiles: ProfileUseCases,
    private val clock: LetterClock
) {
    /** Posts [body] publicly over [place], signed by the current profile. */
    suspend fun post(body: String, place: Place): SkyLetter {
        require(body.isNotBlank()) { "A skywriting needs some words." }
        val trimmed = body.trim()
        require(trimmed.length <= MAX_BODY_LENGTH) {
            "Skywritings must be $MAX_BODY_LENGTH characters or fewer."
        }
        val author = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        return sky.post(
            SkyLetter(
                id = "",
                authorId = author.id,
                authorName = author.displayName,
                authorHandle = author.handle,
                body = trimmed,
                place = place,
                postedAt = clock.now()
            )
        )
    }

    /** The latest skywritings for the map, newest first. */
    suspend fun browse(): List<SkyLetter> = sky.recent(BROWSE_LIMIT)

    companion object {
        const val MAX_BODY_LENGTH = 500
        const val BROWSE_LIMIT = 200
    }
}
