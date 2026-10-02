package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.usecase.Desk
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveDeskUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SyncMailUseCase
import ca.uwaterloo.cs346.pidgin.ui.format.LetterFormats
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class DeskUiState(
    val loading: Boolean = true,
    val dateLine: String = "",
    val greeting: String = "",
    val inFlight: List<LetterRowUi> = emptyList(),
    val received: List<LetterRowUi> = emptyList(),
    val refreshing: Boolean = false
)

class DeskViewModel(
    observeDesk: ObserveDeskUseCase,
    private val syncMail: SyncMailUseCase,
    private val clock: AppClock
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)

    val uiState: StateFlow<DeskUiState> = combine(observeDesk(), refreshing) { desk, isRefreshing ->
        desk.toUiState(clock.zone).copy(refreshing = isRefreshing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeskUiState())

    /** Pull to refresh: check Supabase for letters that have landed. */
    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            try {
                syncMail()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Nothing new can be fetched offline; the Desk still shows local letters.
            } finally {
                refreshing.value = false
            }
        }
    }
}

private fun Desk.toUiState(zone: TimeZone): DeskUiState {
    val local = now.toLocalDateTime(zone)
    val firstName = profile?.displayName?.substringBefore(' ').orEmpty()
    val greeting = LetterFormats.greeting(local.time)
    return DeskUiState(
        loading = false,
        dateLine = LetterFormats.scriptDate(local.date),
        greeting = if (firstName.isEmpty()) "$greeting." else "$greeting, $firstName.",
        inFlight = inFlight.map { it.toInFlightRow(now, zone) },
        received = received.map { it.toReceivedRow(now, zone) }
    )
}
