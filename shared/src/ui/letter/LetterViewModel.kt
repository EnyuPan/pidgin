package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.letter.Landing
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterUseCases
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.letter.pigeonFlying
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LetterUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val sending: Boolean = false,
    val markingReadIds: Set<String> = emptySet(),
    // Sent letters whose pigeon is still in the air.
    val inFlight: List<Letter> = emptyList(),
    // Sent letters whose pigeon is back home but that haven't landed yet.
    val waitingToLand: List<Letter> = emptyList(),
    val received: List<Letter> = emptyList(),
    val message: String? = null,
    val readMessage: String? = null,
    val readMessageLetterId: String? = null,
    val sentLetterId: String? = null,
    val recipientMatches: List<Profile> = emptyList()
) {
    val remainingPigeons: Int
        get() = (LetterUseCases.MAX_IN_FLIGHT_PIGEONS - inFlight.size).coerceAtLeast(0)

    val canWriteLetter: Boolean
        get() = remainingPigeons > 0
}

class LetterViewModel(private val letters: LetterUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(LetterUiState())
    val state = mutableState.asStateFlow()
    private var recipientSearch: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (mutableState.value.refreshing) return
        viewModelScope.launch {
            mutableState.update { it.copy(refreshing = true, message = null) }
            try {
                val sent = letters.sent()
                val received = letters.received()
                val now = letters.now()
                mutableState.update {
                    it.copy(
                        inFlight = sent.filter { letter -> letter.pigeonFlying(now) },
                        waitingToLand = sent.filter { letter ->
                            !letter.pigeonFlying(now) && letter.arrivesAt > now
                        },
                        received = received,
                        loading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        loading = false,
                        message = e.message ?: "Could not load your letters. Try again."
                    )
                }
            } finally {
                mutableState.update { it.copy(refreshing = false) }
            }
        }
    }

    fun send(
        recipientHandle: String,
        body: String,
        origin: Place,
        destination: Place,
        stationery: Stationery = Stationery.Default,
        landing: Landing = Landing.PigeonSpeed
    ) {
        if (mutableState.value.sending) return
        viewModelScope.launch {
            mutableState.update { it.copy(sending = true, message = null, sentLetterId = null) }
            try {
                val sent = letters.send(
                    recipientHandle,
                    body,
                    origin,
                    destination,
                    stationery,
                    landing
                )
                mutableState.update { it.copy(sentLetterId = sent.id) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(message = e.message ?: "Could not send the letter. Try again.")
                }
            } finally {
                mutableState.update { it.copy(sending = false) }
            }
        }
    }

    fun markRead(letterId: String) {
        mutableState.update { it.copy(readMessage = null, readMessageLetterId = null) }
        val letter = mutableState.value.received.firstOrNull { it.id == letterId } ?: return
        if (!letter.isUnread || letterId in mutableState.value.markingReadIds) return

        viewModelScope.launch {
            mutableState.update {
                it.copy(markingReadIds = it.markingReadIds + letterId)
            }
            try {
                val readAt = letters.markRead(letterId)
                mutableState.update { state ->
                    state.copy(
                        received = state.received.map { received ->
                            if (received.id == letterId) {
                                received.copy(readAt = readAt)
                            } else {
                                received
                            }
                        },
                        markingReadIds = state.markingReadIds - letterId
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        markingReadIds = it.markingReadIds - letterId,
                        readMessage = e.message ?: "Could not mark this letter as read. Try again.",
                        readMessageLetterId = letterId
                    )
                }
            }
        }
    }

    /** Looks up usernames matching [query] as it is typed, after a short pause. */
    fun searchRecipients(query: String) {
        recipientSearch?.cancel()
        if (query.isBlank()) {
            mutableState.update { it.copy(recipientMatches = emptyList()) }
            return
        }
        recipientSearch = viewModelScope.launch {
            delay(RECIPIENT_SEARCH_DEBOUNCE_MILLIS)
            val matches = try {
                letters.searchRecipients(query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Suggestions are a convenience; typing the full username still works.
                emptyList()
            }
            mutableState.update { it.copy(recipientMatches = matches) }
        }
    }

    fun clearRecipientMatches() {
        recipientSearch?.cancel()
        mutableState.update { it.copy(recipientMatches = emptyList()) }
    }

    fun clearSentResult() {
        mutableState.update { it.copy(sentLetterId = null) }
    }

    fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private companion object {
        const val RECIPIENT_SEARCH_DEBOUNCE_MILLIS = 250L
    }
}
