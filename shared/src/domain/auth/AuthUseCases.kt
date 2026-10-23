package ca.uwaterloo.cs346.pidgin.domain.auth

class AuthUseCases(private val repository: AuthRepository) {
    val user = repository.user

    suspend fun signIn(email: String, password: String) {
        validate(email, password)
        repository.signIn(email.trim(), password)
    }

    suspend fun signUp(email: String, password: String) {
        validate(email, password)
        repository.signUp(email.trim(), password)
    }

    suspend fun signOut() = repository.signOut()

    private fun validate(email: String, password: String) {
        require(email.trim().contains('@')) { "Enter your email address." }
        require(password.isNotEmpty()) { "Enter your password." }
    }
}
