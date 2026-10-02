package ca.uwaterloo.cs346.pidgin.data.repository

import ca.uwaterloo.cs346.pidgin.data.local.LetterDao
import ca.uwaterloo.cs346.pidgin.data.local.toDomain
import ca.uwaterloo.cs346.pidgin.data.local.toEntity
import ca.uwaterloo.cs346.pidgin.data.remote.LetterRemoteDataSource
import ca.uwaterloo.cs346.pidgin.data.remote.toDto
import ca.uwaterloo.cs346.pidgin.data.remote.toReceivedEntity
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room is what the UI reads, so letters show up instantly and work offline. Supabase is
 * used to carry letters between users: sent letters are uploaded, and landed letters
 * for this user are downloaded into Room.
 */
class LetterRepositoryImpl(private val dao: LetterDao, private val remote: LetterRemoteDataSource) :
    LetterRepository {
    override fun observeLetters(): Flow<List<Letter>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeLetter(id: String): Flow<Letter?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun send(letter: Letter, sender: Profile) {
        // Letters without a Pigeon ID never leave the device, so they count as uploaded.
        dao.upsert(letter.toEntity(uploaded = letter.correspondentHandle == null))
        tryUpload(letter, sender)
    }

    override suspend fun markOpened(id: String, openedAt: Instant) {
        dao.markOpened(id, openedAt.toEpochMilliseconds())
    }

    override suspend fun sync(profile: Profile, now: Instant) {
        if (!remote.isEnabled) return
        dao.pendingUploads().forEach { tryUpload(it.toDomain(), profile) }
        val landed = remote.fetchLanded(profile.handle, now)
        dao.insertIfAbsent(landed.map { it.toReceivedEntity() })
    }

    /** Uploads one letter. Failures are left for the next [sync] to retry. */
    private suspend fun tryUpload(letter: Letter, sender: Profile) {
        if (!remote.isEnabled || letter.correspondentHandle == null) return
        try {
            remote.upload(letter.toDto(sender))
            dao.markUploaded(letter.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline or Supabase unavailable: the letter stays pending.
        }
    }
}
