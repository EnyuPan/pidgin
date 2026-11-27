package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.ui.components.StationerySheet
import ca.uwaterloo.cs346.pidgin.ui.components.stationeryLook
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * Choosing what a letter is written on while writing it: a row of papers and a row of
 * hands. Picking one changes the paper straight away, and the words stay as they are.
 */
@Composable
fun StationeryChooser(stationery: Stationery, onChange: (Stationery) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChooserRow("Paper") {
            LetterPaper.entries.forEach { paper ->
                val choice = stationery.copy(paper = paper)
                Choice(
                    label = paper.label,
                    selected = paper == stationery.paper,
                    onClick = { onChange(choice) }
                ) {
                    StationerySheet(
                        stationery = Stationery(paper = paper),
                        compact = true,
                        ruled = false,
                        modifier = Modifier.size(width = 64.dp, height = 46.dp)
                    ) {}
                }
            }
        }
        ChooserRow("Hand") {
            LetterFont.entries.forEach { font ->
                Choice(
                    label = font.label,
                    selected = font == stationery.font,
                    onClick = { onChange(stationery.copy(font = font)) }
                ) {
                    val look = stationeryLook(Stationery(font = font))
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 46.dp)
                            .border(1.dp, PidginTheme.colors.rule),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Aa", style = look.textStyle)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChooserRow(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = PidginTheme.colors.ink2)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) { content() }
    }
}

@Composable
private fun Choice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    swatch: @Composable () -> Unit
) {
    val colors = PidginTheme.colors
    Column(
        modifier = Modifier
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .border(if (selected) 2.dp else 0.dp, if (selected) colors.ink else colors.paper)
                .padding(3.dp)
        ) { swatch() }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.ink else colors.ink2
        )
    }
}
