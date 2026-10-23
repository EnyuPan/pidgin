package ca.uwaterloo.cs346.pidgin.domain.auth

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class AuthUseCasesTest {
    private val auth = AuthUseCases(
        object : AuthRepository {
            override val user = MutableStateFlow<AuthUser?>(null)
            override suspend fun signIn(email: String, password: String): Unit =
                error("Invalid credentials must not reach the repository")
            override suspend fun signUp(email: String, password: String): Unit =
                error("Invalid credentials must not reach the repository")
            override suspend fun signOut() = Unit
        }
    )

    @Test
    fun `reject invalid email`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            auth.signIn("invalid-email", "password")
        }
    }

    @Test
    fun `reject empty password`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            auth.signUp("test@example.com", "")
        }
    }
}
