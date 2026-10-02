package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveSkyUseCase
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** One pigeon on the map: where it left, where it's going, and where it is now. */
data class FlightUi(
    val row: LetterRowUi,
    val origin: Place,
    val destination: Place,
    val progress: Double,
    val latitude: Double,
    val longitude: Double
)

data class SkyUiState(
    val loading: Boolean = true,
    val summary: String = "",
    val flights: List<FlightUi> = emptyList()
)

class SkyViewModel(observeSky: ObserveSkyUseCase, private val clock: AppClock) : ViewModel() {
    val uiState: StateFlow<SkyUiState> = observeSky()
        .map { flights ->
            val now = clock.now()
            SkyUiState(
                loading = false,
                summary = when (flights.size) {
                    0 -> "No pigeons of yours in the air right now."
                    1 -> "One of yours in flight."
                    else -> "${flights.size} of yours in flight."
                },
                flights = flights.map { flight ->
                    val row = flight.letter.toInFlightRow(now, clock.zone)
                    val percent = (flight.progress * 100).roundToInt()
                    FlightUi(
                        row = row.copy(subtitle = "${row.subtitle}. $percent% of the way."),
                        origin = flight.letter.origin,
                        destination = flight.letter.destination,
                        progress = flight.progress,
                        latitude = flight.latitude,
                        longitude = flight.longitude
                    )
                }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SkyUiState())
}
