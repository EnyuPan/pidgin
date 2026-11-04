package ca.uwaterloo.cs346.pidgin.ui.friend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendUseCases
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendUiState(
    val loading: Boolean = true,
    val friends: List<Profile> = emptyList(),
    val message: String? = null
)

class FriendViewModel(private val friends: FriendUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(FriendUiState())
    val state = mutableState.asStateFlow()
    private var loading = false

    init {
        load()
    }

    fun load() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true, message = null) }
            try {
                mutableState.update { it.copy(friends = friends.listFriends()) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(message = e.message ?: "Could not load your friends. Try again.")
                }
            } finally {
                loading = false
                mutableState.update { it.copy(loading = false) }
            }
        }
    }
}
