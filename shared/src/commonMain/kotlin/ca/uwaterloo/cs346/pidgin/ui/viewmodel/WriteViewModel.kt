package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveDraftUseCase
import ca.uwaterloo.cs346.pidgin.ui.format.LetterFormats
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

data class WriteUiState(
    val loading: Boolean = true,
    /** The draft was sealed or deleted somewhere else. */
    val missing: Boolean = false,
    val body: String = "",
    val dateStamp: String = ""
) {
    val wordCount: Int get() = body.split(Regex("\\s+")).count { it.isNotBlank() }
    val canSeal: Boolean get() = body.isNotBlank()
}

sealed interface WriteEvent {
    data class GoToSeal(val draftId: String) : WriteEvent

    data object Closed : WriteEvent
}

/**
 * The writing screen. Every keystroke updates the state straight away, but the draft is
 * only saved to the database once typing pauses, so we are not writing to disk on
 * every character. Leaving the screen any way at all (Close, Seal, or the system back
 * gesture) saves whatever is left, see [onCleared].
 */
@OptIn(FlowPreview::class)
class WriteViewModel(
    private val draftId: String,
    private val getDraft: GetDraftUseCase,
    private val saveDraft: SaveDraftUseCase,
    private val clock: AppClock,
    /** Outlives this ViewModel, so the final save in [onCleared] can finish. */
    private val appScope: CoroutineScope
) : ViewModel() {
    private val _uiState = MutableStateFlow(WriteUiState())
    val uiState: StateFlow<WriteUiState> = _uiState.asStateFlow()

    private val _events = Channel<WriteEvent>(Channel.BUFFERED)
    val events: Flow<WriteEvent> = _events.receiveAsFlow()

    private var draft: Draft? = null

    init {
        viewModelScope.launch {
            val loaded = getDraft(draftId)
            draft = loaded
            _uiState.value = if (loaded == null) {
                WriteUiState(loading = false, missing = true)
            } else {
                WriteUiState(
                    loading = false,
                    body = loaded.body,
                    dateStamp = LetterFormats.stampDate(
                        loaded.createdAt.toLocalDateTime(clock.zone).date
                    )
                )
            }
            // Autosave: wait for a pause in typing, then save the latest words.
            _uiState
                .map { it.body }
                .drop(1)
                .debounce(AUTOSAVE_DELAY)
                .collect { save(it) }
        }
    }

    fun onBodyChange(body: String) {
        _uiState.value = _uiState.value.copy(body = body)
    }

    fun onSealClick() {
        if (!_uiState.value.canSeal) return
        viewModelScope.launch {
            save(_uiState.value.body)
            _events.send(WriteEvent.GoToSeal(draftId))
        }
    }

    fun onClose() {
        viewModelScope.launch {
            save(_uiState.value.body)
            _events.send(WriteEvent.Closed)
        }
    }

    override fun onCleared() {
        val body = _uiState.value.body
        appScope.launch { save(body) }
    }

    private suspend fun save(body: String) {
        val current = draft ?: return
        if (current.body == body) return
        saveDraft(current, body)
        draft = current.copy(body = body)
    }

    companion object {
        val AUTOSAVE_DELAY = 600.milliseconds
    }
}
