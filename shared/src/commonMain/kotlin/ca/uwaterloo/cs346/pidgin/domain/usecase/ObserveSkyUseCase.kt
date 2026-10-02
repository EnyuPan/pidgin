package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.GreatCircle
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A pigeon currently in the air, with where it is right now. */
data class Flight(
    val letter: Letter,
    val progress: Double,
    val latitude: Double,
    val longitude: Double
)

/** Every pigeon you have in the air, with positions that move as time passes. */
class ObserveSkyUseCase(private val letters: LetterRepository, private val clock: AppClock) {
    operator fun invoke(): Flow<List<Flight>> = combine(
        letters.observeLetters(),
        clock.ticks(30.seconds)
    ) { all, now ->
        all
            .filter { it.direction == LetterDirection.SENT && !it.hasLanded(now) }
            .sortedBy { it.arrivesAt }
            .map { letter ->
                val progress = letter.progress(now)
                val (lat, lon) = GreatCircle.interpolate(
                    letter.origin,
                    letter.destination,
                    progress
                )
                Flight(letter, progress, lat, lon)
            }
    }
}
