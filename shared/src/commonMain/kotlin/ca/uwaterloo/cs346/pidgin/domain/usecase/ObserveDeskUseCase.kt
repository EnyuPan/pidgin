package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class Desk(
    val profile: Profile?,
    /** Letters you sent that are still on their way, soonest landing first. */
    val inFlight: List<Letter>,
    /** Letters that have landed for you, newest first. */
    val received: List<Letter>,
    val now: Instant
)

/** The home screen: what's flying and what's landed, refreshed as time passes. */
class ObserveDeskUseCase(
    private val letters: LetterRepository,
    private val profiles: ProfileRepository,
    private val clock: AppClock
) {
    operator fun invoke(): Flow<Desk> = combine(
        profiles.observeProfile(),
        letters.observeLetters(),
        clock.ticks()
    ) { profile, all, now ->
        Desk(
            profile = profile,
            inFlight = all
                .filter { it.direction == LetterDirection.SENT && !it.hasLanded(now) }
                .sortedBy { it.arrivesAt },
            received = all
                .filter { it.isIncoming && it.hasLanded(now) }
                .sortedByDescending { it.arrivesAt },
            now = now
        )
    }
}
