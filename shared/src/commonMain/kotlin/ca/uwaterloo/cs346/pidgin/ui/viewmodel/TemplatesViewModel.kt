package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetTemplatesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.StartDraftUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class TemplatesUiState(
    val templates: List<LetterTemplate> = emptyList(),
    val starting: Boolean = false
)

class TemplatesViewModel(
    private val getTemplates: GetTemplatesUseCase,
    private val startDraft: StartDraftUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(TemplatesUiState())
    val uiState: StateFlow<TemplatesUiState> = _uiState.asStateFlow()

    private val _draftStarted = Channel<String>(Channel.BUFFERED)

    /**
     * One-time event carrying the new draft's id, so the screen can navigate to it.
     * A Channel delivers each event once, unlike state, which is re-read on rotation.
     */
    val draftStarted: Flow<String> = _draftStarted.receiveAsFlow()

    init {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(templates = getTemplates())
        }
    }

    /** Starts a draft from [template], or a blank page when it is null. */
    fun start(template: LetterTemplate?) {
        if (_uiState.value.starting) return
        _uiState.value = _uiState.value.copy(starting = true)
        viewModelScope.launch {
            val id = startDraft(template?.opening)
            _uiState.value = _uiState.value.copy(starting = false)
            _draftStarted.send(id)
        }
    }
}
