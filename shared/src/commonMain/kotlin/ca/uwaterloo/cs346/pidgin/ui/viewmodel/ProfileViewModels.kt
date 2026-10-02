package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetPlacesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveDovecoteUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveProfileUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileSetupUiState(
    val loading: Boolean = true,
    val isEditing: Boolean = false,
    val places: List<Place> = emptyList(),
    val displayName: String = "",
    val handle: String = "",
    val home: Place? = null,
    val bio: String = "",
    val mood: String = "",
    /** Comma-separated while editing; split into a list when saved. */
    val interests: String = "",
    val acceptsStrangers: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null
) {
    val canSave: Boolean get() = !saving &&
        displayName.isNotBlank() &&
        handle.isNotBlank() &&
        home != null
}

/** Setting up (or editing) your dovecote: name, Pigeon ID, and home city. */
class ProfileSetupViewModel(
    private val observeProfile: ObserveProfileUseCase,
    private val saveProfile: SaveProfileUseCase,
    private val getPlaces: GetPlacesUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    val uiState: StateFlow<ProfileSetupUiState> = _uiState.asStateFlow()

    private val _saved = Channel<Unit>(Channel.BUFFERED)
    val saved: Flow<Unit> = _saved.receiveAsFlow()

    init {
        viewModelScope.launch {
            val places = getPlaces()
            val existing = observeProfile().first()
            _uiState.value = if (existing == null) {
                ProfileSetupUiState(loading = false, places = places)
            } else {
                ProfileSetupUiState(
                    loading = false,
                    isEditing = true,
                    places = places,
                    displayName = existing.displayName,
                    handle = existing.handle,
                    home = existing.home,
                    bio = existing.bio,
                    mood = existing.mood,
                    interests = existing.interests.joinToString(", "),
                    acceptsStrangers = existing.acceptsStrangers
                )
            }
        }
    }

    fun onDisplayNameChange(value: String) = _uiState.update {
        it.copy(displayName = value, error = null)
    }

    fun onHandleChange(value: String) = _uiState.update { it.copy(handle = value, error = null) }

    fun onHomeChange(value: Place) = _uiState.update { it.copy(home = value, error = null) }

    fun onBioChange(value: String) = _uiState.update { it.copy(bio = value) }

    fun onMoodChange(value: String) = _uiState.update { it.copy(mood = value) }

    fun onInterestsChange(value: String) = _uiState.update { it.copy(interests = value) }

    fun onAcceptsStrangersChange(value: Boolean) = _uiState.update {
        it.copy(acceptsStrangers = value)
    }

    fun onSave() {
        val state = _uiState.value
        val home = state.home ?: return
        if (!state.canSave) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                saveProfile(
                    Profile(
                        displayName = state.displayName,
                        handle = state.handle,
                        home = home,
                        bio = state.bio,
                        mood = state.mood,
                        interests = state.interests.split(','),
                        acceptsStrangers = state.acceptsStrangers
                    )
                )
                _saved.send(Unit)
            } catch (e: IllegalArgumentException) {
                _uiState.update { it.copy(saving = false, error = e.message) }
            }
        }
    }
}

data class DovecoteUiState(
    val loading: Boolean = true,
    val displayName: String = "",
    val handle: String = "",
    val homeLine: String = "",
    val bio: String = "",
    val mood: String = "",
    val interests: String = "",
    val acceptsStrangers: Boolean = false,
    val lettersSent: Int = 0,
    val lettersReceived: Int = 0,
    val waitingForFutureYou: Int = 0
)

/** Your profile as others would see it, plus your letter counts. */
class DovecoteViewModel(observeDovecote: ObserveDovecoteUseCase) : ViewModel() {
    val uiState: StateFlow<DovecoteUiState> = observeDovecote()
        .map { dovecote ->
            val profile = dovecote.profile
            DovecoteUiState(
                loading = false,
                displayName = profile?.displayName.orEmpty(),
                handle = profile?.handle.orEmpty(),
                homeLine = profile?.home?.let { "${it.name}, ${it.country}" }.orEmpty(),
                bio = profile?.bio.orEmpty(),
                mood = profile?.mood.orEmpty(),
                interests = profile?.interests.orEmpty().joinToString(", "),
                acceptsStrangers = profile?.acceptsStrangers ?: false,
                lettersSent = dovecote.lettersSent,
                lettersReceived = dovecote.lettersReceived,
                waitingForFutureYou = dovecote.waitingForFutureYou
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DovecoteUiState())
}
