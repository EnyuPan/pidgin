package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import kotlin.time.Instant

/**
 * A skywriting: a short public letter posted over a place for anyone to read on the Sky
 * map, rather than sent to one recipient.
 */
data class SkyLetter(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val body: String,
    val place: Place,
    val postedAt: Instant,
    val stationery: Stationery = Stationery.Default,
    /** The author's voice, for anyone reading the sky to hear. */
    val voiceMemo: EnclosedVoiceMemo? = null
)

interface SkyRepository {
    suspend fun post(letter: SkyLetter): SkyLetter

    /** The latest skywritings, newest first. */
    suspend fun recent(limit: Int): List<SkyLetter>
}
