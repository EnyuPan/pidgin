package ca.uwaterloo.cs346.pidgin.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.ThemeChips
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import org.koin.compose.viewmodel.koinViewModel

private enum class AuthPage { Welcome, SignIn, Begin }

/**
 * The front door (docs/wire-vellum.png, screen 1): one line, one button, the wordmark
 * does the work. Begin starts a new dovecote; signing in is the quiet second path.
 */
@Composable
fun AuthScreen(viewModel: AuthViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(AuthPage.Welcome) }

    when (page) {
        AuthPage.Welcome -> WelcomePage(
            onBegin = {
                viewModel.clearMessage()
                page = AuthPage.Begin
            },
            onSignIn = {
                viewModel.clearMessage()
                page = AuthPage.SignIn
            }
        )

        AuthPage.SignIn -> AuthFormPage(
            title = "Welcome back",
            submitLabel = if (state.busy) "Opening your dovecote..." else "Sign in",
            busy = state.busy,
            message = state.message,
            onSubmit = viewModel::signIn,
            onBack = {
                viewModel.clearMessage()
                page = AuthPage.Welcome
            },
            switchText = "New here? Begin instead",
            onSwitch = {
                viewModel.clearMessage()
                page = AuthPage.Begin
            }
        )

        AuthPage.Begin -> AuthFormPage(
            title = "Begin",
            submitLabel = if (state.busy) "Building your dovecote..." else "Create my dovecote",
            busy = state.busy,
            message = state.message,
            onSubmit = viewModel::signUp,
            onBack = {
                viewModel.clearMessage()
                page = AuthPage.Welcome
            },
            switchText = "Already have a dovecote? Sign in",
            onSwitch = {
                viewModel.clearMessage()
                page = AuthPage.SignIn
            }
        )
    }
}

@Composable
private fun WelcomePage(onBegin: () -> Unit, onSignIn: () -> Unit) {
    val colors = PidginTheme.colors
    PaperScreen(horizontalAlignment = Alignment.CenterHorizontally) {
        ThemeChips(modifier = Modifier.align(Alignment.End))
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Pidgin",
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Say it like it matters.\nReal letters, sent at pigeon speed.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink2,
                textAlign = TextAlign.Center
            )
        }
        PidginButton("Begin", onClick = onBegin, modifier = Modifier.fillMaxWidth())
        TextAction(
            "Already have a dovecote? Sign in",
            onClick = onSignIn,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun AuthFormPage(
    title: String,
    submitLabel: String,
    busy: Boolean,
    message: String?,
    onSubmit: (String, String) -> Unit,
    onBack: () -> Unit,
    switchText: String,
    onSwitch: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    PaperScreen {
        TextAction("Back", onClick = onBack)
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = PidginTheme.colors.ink
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            InkField(
                label = "Email",
                value = email,
                onValueChange = { email = it },
                enabled = !busy,
                keyboardType = KeyboardType.Email
            )
            InkField(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                enabled = !busy,
                keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation()
            )
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        PidginButton(
            submitLabel,
            onClick = { onSubmit(email, password) },
            enabled = !busy && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
        TextAction(
            switchText,
            onClick = { if (!busy) onSwitch() },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** A labelled line to write on: the label above, the writing, a rule beneath. */
@Composable
private fun InkField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val colors = PidginTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.ink2)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.ink),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            modifier = Modifier.fillMaxWidth()
        ) { inner ->
            Row { Box(Modifier.weight(1f)) { inner() } }
        }
        Rule()
    }
}
