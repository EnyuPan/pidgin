package ca.uwaterloo.cs346.pidgin.ui.sky

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import ca.uwaterloo.cs346.pidgin.domain.sky.MapLayer
import ca.uwaterloo.cs346.pidgin.domain.sky.MapStyle
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyUseCases
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SkyUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val posting: Boolean = false,
    val letters: List<SkyLetter> = emptyList(),
    val message: String? = null,
    /** Set right after the user's own skywriting goes up, so the map can fly to it. */
    val postedLetterId: String? = null,
    /** Roughly where the device is, once "Near me" has found it. */
    val myLocation: Coordinates? = null,
    val locating: Boolean = false,
    val locationNote: String? = null
)

class SkyViewModel(private val sky: SkyUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(SkyUiState())
    val state = mutableState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (mutableState.value.refreshing) return
        viewModelScope.launch {
            mutableState.update { it.copy(refreshing = true, message = null) }
            try {
                val letters = sky.browse()
                mutableState.update { it.copy(letters = letters, loading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        loading = false,
                        message = e.message ?: "Could not reach the sky. Try again."
                    )
                }
            } finally {
                mutableState.update { it.copy(refreshing = false) }
            }
        }
    }

    /** Posts over exactly [place]. */
    fun post(body: String, place: Place, stationery: Stationery = Stationery.Default) =
        launchPost { sky.post(body, place, stationery) }

    /** Posts over roughly where the device is, or over [fallback] when that is unknown. */
    fun postFromHere(
        body: String,
        fallback: Place,
        stationery: Stationery = Stationery.Default,
        voiceMemo: VoiceMemo? = null
    ) = launchPost { sky.postFromHere(body, fallback, stationery, voiceMemo) }

    /** Finds roughly where the device is, for the map's "Near me". */
    fun locate() {
        if (mutableState.value.locating) return
        viewModelScope.launch {
            mutableState.update { it.copy(locating = true, locationNote = null) }
            val here = sky.whereAmI()
            mutableState.update {
                it.copy(
                    locating = false,
                    myLocation = here ?: it.myLocation,
                    locationNote = if (here == null) {
                        "This device isn't sharing a location, so the map stays put."
                    } else {
                        null
                    }
                )
            }
        }
    }

    /** One basemap square as image bytes, or null when it cannot be fetched right now. */
    suspend fun tile(style: MapStyle, layer: MapLayer, zoom: Int, x: Int, y: Int): ByteArray? =
        try {
            sky.tile(style, layer, zoom, x, y)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    fun clearPostedResult() {
        mutableState.update { it.copy(postedLetterId = null) }
    }

    fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private fun launchPost(posting: suspend () -> SkyLetter) {
        if (mutableState.value.posting) return
        viewModelScope.launch {
            mutableState.update { it.copy(posting = true, message = null, postedLetterId = null) }
            try {
                val posted = posting()
                mutableState.update {
                    it.copy(letters = listOf(posted) + it.letters, postedLetterId = posted.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(message = e.message ?: "Could not post to the sky. Try again.")
                }
            } finally {
                mutableState.update { it.copy(posting = false) }
            }
        }
    }
}
