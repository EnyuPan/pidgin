package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    // False until the first load succeeds, so a failed load is not mistaken for "no profile".
    val loaded: Boolean = false,
    val profile: Profile? = null,
    val editing: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null
)

class ProfileViewModel(private val profiles: ProfileUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(ProfileUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() = run {
        val profile = profiles.myProfile()
        mutableState.update { it.copy(loaded = true, profile = profile) }
        null
    }

    fun create(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String>,
        homeCityId: String?
    ) = run {
        val profile = profiles.createProfile(handle, displayName, bio, interests, homeCityId)
        mutableState.update { it.copy(profile = profile) }
        "Profile created."
    }

    fun update(
        handle: String,
        displayName: String,
        bio: String,
        interests: List<String>,
        homeCityId: String?
    ) = run {
        val profile = profiles.updateProfile(handle, displayName, bio, interests, homeCityId)
        mutableState.update { it.copy(profile = profile, editing = false) }
        "Profile saved."
    }

    fun startEditing() {
        mutableState.update { it.copy(editing = true, message = null) }
    }

    fun cancelEditing() {
        mutableState.update { it.copy(editing = false, message = null) }
    }

    private fun run(action: suspend () -> String?) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val message = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                e.message
            } catch (e: IllegalStateException) {
                e.message
            } catch (_: Exception) {
                "Could not connect. Check your connection and try again."
            }
            mutableState.update { it.copy(busy = false, message = message) }
        }
    }
}
