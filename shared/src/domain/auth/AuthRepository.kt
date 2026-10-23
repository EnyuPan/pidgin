package ca.uwaterloo.cs346.pidgin.domain.auth

import kotlinx.coroutines.flow.StateFlow

// Tokens stay inside the data layer; UI only sees the account identity.
data class AuthUser(val id: String, val email: String)

interface AuthRepository {
    val user: StateFlow<AuthUser?>
    suspend fun signIn(email: String, password: String)
    suspend fun signUp(email: String, password: String)
    suspend fun signOut()
}
