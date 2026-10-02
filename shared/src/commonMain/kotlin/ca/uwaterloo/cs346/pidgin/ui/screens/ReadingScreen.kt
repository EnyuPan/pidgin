package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.LinedPaper
import ca.uwaterloo.cs346.pidgin.ui.components.PaperLineHeight
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Postmark
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ReadingUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ReadingViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReadingRoute(
    letterId: String,
    onBack: () -> Unit,
    onDraftStarted: (draftId: String) -> Unit,
    viewModel: ReadingViewModel = koinViewModel { parametersOf(letterId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.draftStarted.collect(onDraftStarted) }
    ReadingScreen(state = state, onBack = onBack, onWriteBack = viewModel::onWriteBack)
}

/** Wireframe 8. Same paper as writing: a postmark, the letter, a signature in script. */
@Composable
fun ReadingScreen(state: ReadingUiState, onBack: () -> Unit, onWriteBack: () -> Unit) {
    val colors = PidginTheme.colors
    PaperScreen(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextAction("Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
            if (state.postmark.isNotEmpty()) Postmark(state.postmark, Modifier.rotate(-6f))
        }
        LinedPaper(Modifier.weight(1f).fillMaxWidth()) {
            Text(
                state.body,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = PaperLineHeight),
                color = colors.ink
            )
            Spacer(Modifier.height(16.dp))
            Text(state.signature, style = PidginTheme.script.signature, color = colors.ink)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PidginButton(
                "Keep",
                onClick = onBack,
                style = PidginButtonStyle.Outlined,
                modifier = if (state.canWriteBack) Modifier else Modifier.weight(1f)
            )
            if (state.canWriteBack) {
                PidginButton("Write back", onClick = onWriteBack, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Preview
@Composable
private fun ReadingPreview() {
    PidginTheme {
        ReadingScreen(
            state = ReadingUiState(
                loading = false,
                body = "Dear Lacia,\n\nYou asked what the light is like here and I've been " +
                    "trying to answer honestly for a week. It's the colour of the inside of " +
                    "a peach at about six.\n\nCome and see it.",
                signature = "Daniel",
                postmark = listOf("Written", "5 Sep 2026", "Lisbon"),
                canWriteBack = true
            ),
            onBack = {},
            onWriteBack = {}
        )
    }
}
