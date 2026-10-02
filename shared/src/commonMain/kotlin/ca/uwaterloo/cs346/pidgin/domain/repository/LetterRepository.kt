package ca.uwaterloo.cs346.pidgin.domain.repository

import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Sealed letters, sent and received. The domain layer only knows this interface; the
 * data layer decides whether letters come from Room, Supabase, or both.
 */
interface LetterRepository {
    fun observeLetters(): Flow<List<Letter>>

    fun observeLetter(id: String): Flow<Letter?>

    /**
     * Stores a newly sealed letter written by [sender] and sends it on if the recipient
     * has a Pigeon ID. A failed send is retried by [sync].
     */
    suspend fun send(letter: Letter, sender: Profile)

    suspend fun markOpened(id: String, openedAt: Instant)

    /**
     * Retries letters that failed to send earlier, then collects letters addressed to
     * [profile] that have landed by [now].
     */
    suspend fun sync(profile: Profile, now: Instant)
}
