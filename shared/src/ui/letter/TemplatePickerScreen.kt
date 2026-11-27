package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.letter.letterTemplates
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.StationerySheet
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.stationeryLook
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * "Begin with a template" (docs/wire-vellum.png, screen 4): a grid of starting shapes for a
 * letter, or a blank page. Each card is a first line, not a form, shown on the stationery
 * the letter will start on.
 */
@Composable
fun TemplatePickerScreen(
    onBack: () -> Unit,
    onChooseTemplate: (LetterTemplate) -> Unit,
    onStartBlank: () -> Unit
) {
    PaperScreen {
        TextAction("Back", onClick = onBack)
        Text(
            "Begin with a template",
            style = MaterialTheme.typography.headlineMedium,
            color = PidginTheme.colors.ink
        )
        Text(
            "A starting shape. Every line is yours to change.",
            style = MaterialTheme.typography.bodyMedium,
            color = PidginTheme.colors.ink2
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            letterTemplates.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { template ->
                        TemplateCard(
                            template = template,
                            onClick = { onChooseTemplate(template) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        PidginButton(
            text = "Start blank instead",
            onClick = onStartBlank,
            style = PidginButtonStyle.Outlined,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** A template card is a small sheet of the template's stationery, its hint in the template's hand. */
@Composable
private fun TemplateCard(
    template: LetterTemplate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val look = stationeryLook(template.stationery, compact = true)
    StationerySheet(
        stationery = template.stationery,
        compact = true,
        modifier = modifier
            .heightIn(min = 128.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(template.title, style = MaterialTheme.typography.titleMedium, color = look.ink)
            Text("“${template.hint}”", style = look.textStyle.copy(color = look.ink2))
            Text(
                "${template.stationery.paper.label} · ${template.stationery.font.label}",
                style = MaterialTheme.typography.labelSmall,
                color = look.ink2
            )
        }
    }
}
