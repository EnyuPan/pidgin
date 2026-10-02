package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.TemplatesUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.TemplatesViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TemplatesRoute(
    onDraftStarted: (draftId: String) -> Unit,
    onBack: () -> Unit,
    viewModel: TemplatesViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.draftStarted.collect(onDraftStarted) }
    TemplatesScreen(state = state, onBack = onBack, onPick = viewModel::start)
}

/** Wireframe 4. Each template is a first line, not a form. */
@Composable
fun TemplatesScreen(
    state: TemplatesUiState,
    onBack: () -> Unit,
    onPick: (LetterTemplate?) -> Unit
) {
    val colors = PidginTheme.colors
    PaperScreen {
        TextAction("Back", onClick = onBack)
        Text(
            "Begin with a template",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        Text(
            "A starting shape. Every line is yours to change.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink2
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.templates, key = { it.id }) { template ->
                TemplateCard(template, enabled = !state.starting, onClick = { onPick(template) })
            }
        }
        PidginButton(
            "Start blank instead",
            onClick = { onPick(null) },
            style = PidginButtonStyle.Outlined,
            enabled = !state.starting,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun TemplateCard(template: LetterTemplate, enabled: Boolean, onClick: () -> Unit) {
    val colors = PidginTheme.colors
    val shape = RoundedCornerShape(6.dp)
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .clip(shape)
            .background(colors.paper2)
            .border(1.dp, colors.rule, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp)
    ) {
        Text(template.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        Spacer(Modifier.padding(4.dp))
        Text(
            "“${template.opening}”",
            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
            color = colors.ink2
        )
    }
}

@Preview
@Composable
private fun TemplatesPreview() {
    PidginTheme {
        val templates = listOf(
            LetterTemplate("birthday", "A birthday", "Another year of you, which I count as luck."),
            LetterTemplate(
                "apology",
                "An apology",
                "I've been turning it over, and you were right."
            )
        )
        TemplatesScreen(TemplatesUiState(templates = templates), onBack = {}, onPick = {})
    }
}
