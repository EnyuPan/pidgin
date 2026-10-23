package ca.uwaterloo.cs346.pidgin.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AuthScreen(viewModel: AuthViewModel = koinViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showSignUp by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().safeContentPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pidgin", style = MaterialTheme.typography.headlineLarge)
        if (user != null) {
            Text("Welcome, ${user?.email}")
            Button(onClick = viewModel::signOut, enabled = !state.busy) { Text("Sign out") }
        } else if (showSignUp) {
            SignUpPage(state.busy, viewModel::signUp) {
                viewModel.clearMessage()
                showSignUp = false
            }
        } else {
            LoginPage(state.busy, viewModel::signIn) {
                viewModel.clearMessage()
                showSignUp = true
            }
        }
        if (state.busy) Text("Please wait…")
        state.message?.let { Text(it) }
    }
}

@Composable
private fun LoginPage(busy: Boolean, onLogin: (String, String) -> Unit, onSignUp: () -> Unit) {
    Text("Log in", style = MaterialTheme.typography.headlineMedium)
    AuthForm(busy, "Log in", onLogin)
    TextButton(onClick = onSignUp, enabled = !busy) { Text("Create an account") }
}

@Composable
private fun SignUpPage(busy: Boolean, onSignUp: (String, String) -> Unit, onLogin: () -> Unit) {
    Text("Sign up", style = MaterialTheme.typography.headlineMedium)
    AuthForm(busy, "Sign up", onSignUp)
    TextButton(onClick = onLogin, enabled = !busy) { Text("Already have an account? Log in") }
}

@Composable
private fun AuthForm(busy: Boolean, buttonText: String, onSubmit: (String, String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("Email") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Password") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = { onSubmit(email, password) }, enabled = !busy) { Text(buttonText) }
}
