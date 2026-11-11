package ca.uwaterloo.cs346.pidgin.ui.sky

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyUseCases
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
    /** Set right after the user's own skywriting goes up, to greet it on the map. */
    val postedLetterId: String? = null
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

    fun post(body: String, place: Place) {
        if (mutableState.value.posting) return
        viewModelScope.launch {
            mutableState.update { it.copy(posting = true, message = null, postedLetterId = null) }
            try {
                val posted = sky.post(body, place)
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

    fun clearPostedResult() {
        mutableState.update { it.copy(postedLetterId = null) }
    }

    fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }
}
