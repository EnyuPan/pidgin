package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.LinedPaper
import ca.uwaterloo.cs346.pidgin.ui.components.LocalShowMessage
import ca.uwaterloo.cs346.pidgin.ui.components.PaperLineHeight
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.WriteEvent
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.WriteUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.WriteViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun WriteRoute(
    draftId: String,
    onSeal: (draftId: String) -> Unit,
    onClose: () -> Unit,
    viewModel: WriteViewModel = koinViewModel { parametersOf(draftId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is WriteEvent.GoToSeal -> onSeal(event.draftId)
                WriteEvent.Closed -> onClose()
            }
        }
    }
    WriteScreen(
        state = state,
        onBodyChange = viewModel::onBodyChange,
        onSeal = viewModel::onSealClick,
        onClose = viewModel::onClose
    )
}

/** Wireframe 3. Paper is the whole screen; the date stamps itself in script. */
@Composable
fun WriteScreen(
    state: WriteUiState,
    onBodyChange: (String) -> Unit,
    onSeal: () -> Unit,
    onClose: () -> Unit
) {
    val colors = PidginTheme.colors
    val showMessage = LocalShowMessage.current
    val comingSoon = { feature: String -> showMessage("$feature is coming in a later sprint.") }
    PaperScreen(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextAction("Close", onClick = onClose)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TextAction("Stationery", onClick = { comingSoon("Stationery") })
                TextAction("Dictate", onClick = { comingSoon("Dictation") })
            }
        }
        if (state.missing) {
            Text(
                "This draft has already been sealed.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink2,
                modifier = Modifier.weight(1f)
            )
        } else {
            LinedPaper(Modifier.weight(1f).fillMaxWidth()) {
                Text(
                    state.dateStamp,
                    style = PidginTheme.script.stamp.copy(lineHeight = PaperLineHeight),
                    color = colors.ink,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(with(LocalDensity.current) { PaperLineHeight.toDp() }))
                val textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.ink,
                    lineHeight = PaperLineHeight
                )
                BasicTextField(
                    value = state.body,
                    onValueChange = onBodyChange,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(colors.ink),
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (state.body.isEmpty()) {
                            Text("Dear ...", style = textStyle.copy(color = colors.ink2))
                        }
                        inner()
                    }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (state.wordCount == 1) "1 word" else "${state.wordCount} words",
                style = MaterialTheme.typography.labelSmall,
                color = colors.ink2,
                modifier = Modifier.weight(1f)
            )
            PidginButton(
                "Seal this letter",
                onClick = onSeal,
                style = PidginButtonStyle.Outlined,
                enabled = state.canSeal
            )
        }
    }
}

@Preview
@Composable
private fun WritePreview() {
    PidginTheme {
        WriteScreen(
            state = WriteUiState(
                loading = false,
                dateStamp = "11 September 2026",
                body =
                "Dear Min-ji,\n\nI've been meaning to write this for weeks, which is exactly why " +
                    "I'm not sending it as a text. Seoul feels far this month."
            ),
            onBodyChange = {},
            onSeal = {},
            onClose = {}
        )
    }
}
