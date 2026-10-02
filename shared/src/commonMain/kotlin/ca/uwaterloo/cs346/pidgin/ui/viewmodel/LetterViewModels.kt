package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.OpenLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.StartDraftUseCase
import ca.uwaterloo.cs346.pidgin.ui.format.LetterFormats
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

data class LandedUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val sealInitial: String = "",
    /** "From Daniel, Lisbon." */
    val fromLine: String = "",
    /** "Written 6 days ago. Flew 5,700 km." */
    val detailLine: String = ""
)

/** The arrival moment: an envelope, a seal, and the choice to open it. */
class LandedViewModel(
    private val letterId: String,
    private val observeLetter: ObserveLetterUseCase,
    private val openLetter: OpenLetterUseCase,
    private val clock: AppClock
) : ViewModel() {
    val uiState: StateFlow<LandedUiState> = observeLetter(letterId)
        .map { letter ->
            if (letter == null) {
                LandedUiState(loading = false, missing = true)
            } else {
                val now = clock.now()
                val from = if (letter.toSelf) {
                    "From yourself"
                } else {
                    "From ${letter.correspondentName}"
                }
                LandedUiState(
                    loading = false,
                    sealInitial = letter.correspondentName,
                    fromLine = "$from, ${letter.origin.name}.",
                    detailLine = LetterFormats.writtenAgo(letter.writtenAt, now, clock.zone) +
                        if (letter.distanceKm >=
                            1
                        ) {
                            " Flew ${LetterFormats.distance(letter.distanceKm)}."
                        } else {
                            ""
                        }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LandedUiState())

    private val _opened = Channel<String>(Channel.BUFFERED)

    /** Fires with the letter's id once the seal is broken. */
    val opened: Flow<String> = _opened.receiveAsFlow()

    fun onBreakSeal() {
        viewModelScope.launch {
            val letter = observeLetter(letterId).first() ?: return@launch
            openLetter(letter)
            _opened.send(letter.id)
        }
    }
}

data class ReadingUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val body: String = "",
    val signature: String = "",
    val postmark: List<String> = emptyList(),
    val canWriteBack: Boolean = false
)

/** Reading an opened letter, with the option to write back. */
class ReadingViewModel(
    private val letterId: String,
    private val observeLetter: ObserveLetterUseCase,
    private val openLetter: OpenLetterUseCase,
    private val startDraft: StartDraftUseCase,
    private val clock: AppClock
) : ViewModel() {
    val uiState: StateFlow<ReadingUiState> = observeLetter(letterId)
        .map { letter ->
            letter?.toReadingState() ?: ReadingUiState(loading = false, missing = true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingUiState())

    private val _draftStarted = Channel<String>(Channel.BUFFERED)
    val draftStarted: Flow<String> = _draftStarted.receiveAsFlow()

    init {
        // Reaching this screen counts as opening the letter, however the user got here.
        viewModelScope.launch {
            observeLetter(letterId).filterNotNull().first().let { openLetter(it) }
        }
    }

    fun onWriteBack() {
        viewModelScope.launch {
            val letter = observeLetter(letterId).first() ?: return@launch
            val firstName = letter.correspondentName.substringBefore(' ')
            _draftStarted.send(startDraft("Dear $firstName,\n\n"))
        }
    }

    private fun Letter.toReadingState() = ReadingUiState(
        loading = false,
        body = body,
        signature = correspondentName.substringBefore(' '),
        postmark = listOf(
            "Written",
            LetterFormats.shortStampDate(writtenAt.toLocalDateTime(clock.zone).date),
            origin.name
        ),
        canWriteBack = direction == LetterDirection.RECEIVED && !toSelf
    )
}
