package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.format.DeskFormats
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlinx.datetime.LocalDateTime

/**
 * Wireframe 2, the Desk, in its rough first version: today's date in script, a greeting,
 * the way to write a letter, and the two letter lists. The lists stay empty until letters
 * exist (issues #34 and #26); the full Desk is issue #24.
 */
@Composable
fun DeskScreen(now: LocalDateTime, onWriteLetter: () -> Unit, onTabSelected: (Tab) -> Unit) {
    val colors = PidginTheme.colors
    PaperScreen(
        bottomBar = { PidginBottomBar(Tab.Desk, onTabSelected) },
        verticalArrangement = Arrangement.Top
    ) {
        Text(DeskFormats.scriptDate(now.date), style = PidginTheme.script.date, color = colors.ink)
        Spacer(Modifier.height(14.dp))
        Text(
            "${DeskFormats.greeting(now.time)}.",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        Spacer(Modifier.height(14.dp))
        PidginButton("Write a letter", onClick = onWriteLetter)
        Spacer(Modifier.height(18.dp))
        Rule()
        LetterSection("In flight", "No pigeons out. Write someone a letter.")
        LetterSection("Received", "Nothing has landed yet.")
    }
}

@Composable
private fun LetterSection(title: String, emptyText: String) {
    Spacer(Modifier.height(18.dp))
    Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = PidginTheme.colors.ink2)
}

@Preview
@Composable
private fun DeskPreview() {
    PidginTheme {
        DeskScreen(
            now = LocalDateTime(2026, 9, 11, 9, 41),
            onWriteLetter = {},
            onTabSelected = {}
        )
    }
}
