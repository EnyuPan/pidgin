package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ObserveLetterUseCase(private val letters: LetterRepository) {
    operator fun invoke(id: String): Flow<Letter?> = letters.observeLetter(id)
}

/** Breaks the seal. Opening is a choice, and it only happens once. */
class OpenLetterUseCase(private val letters: LetterRepository, private val clock: AppClock) {
    suspend operator fun invoke(letter: Letter) {
        if (!letter.isOpened) letters.markOpened(letter.id, clock.now())
    }
}

/** Sends anything still waiting to go out and collects letters that have landed. */
class SyncMailUseCase(
    private val letters: LetterRepository,
    private val profiles: ProfileRepository,
    private val clock: AppClock
) {
    suspend operator fun invoke() {
        val profile = profiles.observeProfile().first() ?: return
        letters.sync(profile, clock.now())
    }
}
