package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import kotlin.coroutines.cancellation.CancellationException

class SkyUseCases(
    private val sky: SkyRepository,
    private val profiles: ProfileUseCases,
    private val clock: LetterClock,
    private val locations: LocationSource,
    private val tiles: MapTileRepository,
    private val voiceMemos: VoiceMemoRepository
) {
    /** Posts [body] publicly over [place], signed by the current profile. */
    suspend fun post(
        body: String,
        place: Place,
        stationery: Stationery = Stationery.Default,
        voiceMemo: VoiceMemo? = null
    ): SkyLetter {
        require(body.isNotBlank()) { "A skywriting needs some words." }
        val trimmed = body.trim()
        require(trimmed.length <= MAX_BODY_LENGTH) {
            "Skywritings must be $MAX_BODY_LENGTH characters or fewer."
        }
        val author = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        // As with letters, the recording goes up first so a skywriting never points at
        // audio that is not there.
        val enclosed = voiceMemo?.let {
            EnclosedVoiceMemo(voiceMemos.upload(author.id, it), it.durationMillis)
        }
        return sky.post(
            SkyLetter(
                id = "",
                authorId = author.id,
                authorName = author.displayName,
                authorHandle = author.handle,
                body = trimmed,
                place = place,
                postedAt = clock.now(),
                stationery = stationery,
                voiceMemo = enclosed
            )
        )
    }

    /**
     * Posts [body] over roughly where the device is. When the device cannot or may not
     * say where it is, the skywriting goes up over [fallback] instead.
     */
    suspend fun postFromHere(
        body: String,
        fallback: Place,
        stationery: Stationery = Stationery.Default,
        voiceMemo: VoiceMemo? = null
    ): SkyLetter = post(
        body,
        whereAmI()?.let { ApproximatePlaces.near(it) } ?: fallback,
        stationery,
        voiceMemo
    )

    /** Roughly where the device is, for the map's "Near me". Null when unknown. */
    suspend fun whereAmI(): Coordinates? = try {
        locations.approximate()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** The latest skywritings for the map, newest first. */
    suspend fun browse(): List<SkyLetter> = sky.recent(BROWSE_LIMIT)

    /** One square of one sheet of the basemap, as image bytes. */
    suspend fun tile(style: MapStyle, layer: MapLayer, zoom: Int, x: Int, y: Int): ByteArray {
        require(zoom in 0..MAX_TILE_ZOOM) { "No map at zoom $zoom." }
        val count = 1 shl zoom
        require(x in 0 until count && y in 0 until count) { "No map tile there." }
        return tiles.tile(style, layer, zoom, x, y)
    }

    companion object {
        const val MAX_BODY_LENGTH = 500
        const val BROWSE_LIMIT = 200

        /** The basemap's finest level: street level, a few blocks per tile. */
        const val MAX_TILE_ZOOM = 16
    }
}
