package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.DeliveryTiming
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Recipient
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetPlacesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.PlanFlightUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SealLetterUseCase
import ca.uwaterloo.cs346.pidgin.ui.format.LetterFormats
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

enum class TimingChoice { PigeonSpeed, OnDate, StraightAway }

data class SealUiState(
    val loading: Boolean = true,
    val fromName: String = "",
    val home: Place? = null,
    val places: List<Place> = emptyList(),
    val sendToSelf: Boolean = false,
    val recipientName: String = "",
    val recipientPlace: Place? = null,
    val recipientHandle: String = "",
    val timing: TimingChoice = TimingChoice.PigeonSpeed,
    val chosenDate: LocalDate? = null,
    /** The earliest day that can be picked for [TimingChoice.OnDate]. */
    val earliestDate: LocalDate = LocalDate(1970, 1, 1),
    /** For example "Waterloo to Seoul, 5 days". */
    val pigeonSpeedLabel: String = "",
    val sealing: Boolean = false,
    val error: String? = null
) {
    val dateLabel: String get() = chosenDate?.let(LetterFormats::stampDate) ?: "Choose"

    val canSeal: Boolean
        get() = !sealing &&
            home != null &&
            (sendToSelf || (recipientName.isNotBlank() && recipientPlace != null)) &&
            (timing != TimingChoice.OnDate || chosenDate != null)
}

/** The seal and send screen: who it's for, when it lands, and the permanent seal. */
class SealViewModel(
    private val draftId: String,
    private val observeProfile: ObserveProfileUseCase,
    private val getPlaces: GetPlacesUseCase,
    private val planFlight: PlanFlightUseCase,
    private val sealLetter: SealLetterUseCase,
    private val clock: AppClock
) : ViewModel() {
    private val _uiState = MutableStateFlow(SealUiState())
    val uiState: StateFlow<SealUiState> = _uiState.asStateFlow()

    private val _sealed = Channel<Unit>(Channel.BUFFERED)

    /** Fires once the letter is sealed and on its way. */
    val sealed: Flow<Unit> = _sealed.receiveAsFlow()

    init {
        viewModelScope.launch {
            val profile = observeProfile().first()
            _uiState.update {
                it.copy(
                    loading = false,
                    fromName = profile?.displayName.orEmpty(),
                    home = profile?.home,
                    places = getPlaces(),
                    earliestDate = clock.today().plus(1, DateTimeUnit.DAY)
                ).withPigeonSpeedLabel()
            }
        }
    }

    fun onSendToSelfChange(toSelf: Boolean) = updateAndRelabel {
        // Letters to yourself are usually for a chosen day in the future.
        it.copy(
            sendToSelf = toSelf,
            timing = if (toSelf) TimingChoice.OnDate else TimingChoice.PigeonSpeed
        )
    }

    fun onRecipientNameChange(name: String) = updateAndRelabel { it.copy(recipientName = name) }

    fun onRecipientPlaceChange(place: Place) = updateAndRelabel { it.copy(recipientPlace = place) }

    fun onRecipientHandleChange(handle: String) = updateAndRelabel {
        it.copy(recipientHandle = handle)
    }

    fun onTimingChange(timing: TimingChoice) = updateAndRelabel { it.copy(timing = timing) }

    fun onDateChosen(date: LocalDate) = updateAndRelabel {
        it.copy(chosenDate = date, timing = TimingChoice.OnDate)
    }

    fun onSeal() {
        val state = _uiState.value
        if (!state.canSeal) return
        val recipient = if (state.sendToSelf) {
            Recipient.Self
        } else {
            Recipient.Person(
                name = state.recipientName,
                place = checkNotNull(state.recipientPlace),
                handle = state.recipientHandle.trim().removePrefix("@").ifBlank { null }
            )
        }
        val timing = when (state.timing) {
            TimingChoice.PigeonSpeed -> DeliveryTiming.PigeonSpeed
            TimingChoice.StraightAway -> DeliveryTiming.StraightAway
            TimingChoice.OnDate -> DeliveryTiming.OnDate(checkNotNull(state.chosenDate))
        }
        _uiState.update { it.copy(sealing = true, error = null) }
        viewModelScope.launch {
            try {
                sealLetter(draftId, recipient, timing)
                _sealed.send(Unit)
            } catch (e: IllegalArgumentException) {
                _uiState.update { it.copy(sealing = false, error = e.message) }
            } catch (e: IllegalStateException) {
                _uiState.update { it.copy(sealing = false, error = e.message) }
            }
        }
    }

    private fun updateAndRelabel(change: (SealUiState) -> SealUiState) {
        _uiState.update { change(it).copy(error = null).withPigeonSpeedLabel() }
    }

    private fun SealUiState.withPigeonSpeedLabel(): SealUiState {
        val origin = home ?: return this
        val destination = if (sendToSelf) origin else recipientPlace
        val label = if (destination == null) {
            "Pick a city to see how long"
        } else {
            val plan = planFlight(origin, destination, DeliveryTiming.PigeonSpeed)
            "${origin.name} to ${destination.name}, ${LetterFormats.flightLength(plan.duration)}"
        }
        return copy(pigeonSpeedLabel = label)
    }
}
