package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/** Wireframe 1. One line, one button. The wordmark does the work. */
@Composable
fun WelcomeScreen(onBegin: () -> Unit, onSignIn: () -> Unit) {
    PaperScreen(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = "Pidgin",
            style = MaterialTheme.typography.displayLarge,
            color = PidginTheme.colors.ink
        )
        Text(
            text = "Say it like it matters. Real letters, sent at pigeon speed.",
            style = MaterialTheme.typography.bodyLarge,
            color = PidginTheme.colors.ink2,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 260.dp)
        )
        Spacer(Modifier.weight(1f))
        PidginButton("Begin", onClick = onBegin, modifier = Modifier.fillMaxWidth())
        TextAction("Already have a dovecote? Sign in", onClick = onSignIn)
    }
}

@Preview
@Composable
private fun WelcomePreview() {
    PidginTheme { WelcomeScreen(onBegin = {}, onSignIn = {}) }
}
