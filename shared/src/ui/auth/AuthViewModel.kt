package ca.uwaterloo.cs346.pidgin.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUseCases
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(val busy: Boolean = false, val message: String? = null)

class AuthViewModel(private val auth: AuthUseCases) : ViewModel() {
    val user = auth.user
    private val mutableState = MutableStateFlow(AuthUiState())
    val state = mutableState.asStateFlow()

    fun signIn(email: String, password: String) = run {
        auth.signIn(email, password)
        null
    }

    fun signUp(email: String, password: String) = run {
        auth.signUp(email, password)
        "Account created."
    }

    fun clearMessage() {
        mutableState.value = AuthUiState()
    }

    fun signOut() = run {
        auth.signOut()
        "Signed out."
    }

    private fun run(action: suspend () -> String?) {
        if (mutableState.value.busy) return
        mutableState.value = AuthUiState(busy = true)
        viewModelScope.launch {
            try {
                mutableState.value = AuthUiState(message = action())
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                mutableState.value = AuthUiState(message = e.message)
            } catch (e: IllegalStateException) {
                mutableState.value = AuthUiState(message = e.message)
            } catch (_: Exception) {
                mutableState.value =
                    AuthUiState(
                        message = "Could not connect. Check your connection and project settings."
                    )
            }
        }
    }
}
