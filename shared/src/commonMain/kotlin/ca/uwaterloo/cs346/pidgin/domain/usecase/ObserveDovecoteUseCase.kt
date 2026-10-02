package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class Dovecote(
    val profile: Profile?,
    val lettersSent: Int,
    val lettersReceived: Int,
    val waitingForFutureYou: Int
)

/** Your profile and letter counts. */
class ObserveDovecoteUseCase(
    private val letters: LetterRepository,
    private val profiles: ProfileRepository,
    private val clock: AppClock
) {
    operator fun invoke(): Flow<Dovecote> = combine(
        profiles.observeProfile(),
        letters.observeLetters(),
        clock.ticks()
    ) { profile, all, now ->
        Dovecote(
            profile = profile,
            lettersSent = all.count { it.direction == LetterDirection.SENT && !it.toSelf },
            lettersReceived = all.count { it.isIncoming && it.hasLanded(now) },
            waitingForFutureYou = all.count { it.toSelf && !it.hasLanded(now) }
        )
    }
}
