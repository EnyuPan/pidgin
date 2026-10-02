package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SyncMailUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StartDestination { Welcome, Desk }

/**
 * App-wide state: which screen to open on, and checking for new mail in the background
 * while the app is open.
 */
class AppViewModel(
    private val observeProfile: ObserveProfileUseCase,
    private val syncMail: SyncMailUseCase
) : ViewModel() {
    private val _startDestination = MutableStateFlow<StartDestination?>(null)

    /** Null until we know whether the user has set up a dovecote. */
    val startDestination: StateFlow<StartDestination?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = observeProfile().first()
            _startDestination.value =
                if (profile == null) StartDestination.Welcome else StartDestination.Desk
        }
        // Runs off the main thread inside Ktor and Room, so the UI never waits on it.
        viewModelScope.launch {
            while (isActive) {
                try {
                    syncMail()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Offline: try again next round.
                }
                delay(SYNC_INTERVAL)
            }
        }
    }

    private companion object {
        val SYNC_INTERVAL = 5.minutes
    }
}
