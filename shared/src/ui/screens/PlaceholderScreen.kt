package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * Stands in for a screen that is not built yet, in the same paper style. A main screen
 * shows the bottom bar with its [tab] selected; any other screen gets a Back action.
 */
@Composable
fun PlaceholderScreen(
    title: String,
    description: String,
    tab: Tab? = null,
    onTabSelected: (Tab) -> Unit = {},
    onBack: (() -> Unit)? = null,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    val colors = PidginTheme.colors
    PaperScreen(bottomBar = tab?.let { { PidginBottomBar(it, onTabSelected) } }) {
        onBack?.let { TextAction("Back", onClick = it) }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(description, style = MaterialTheme.typography.bodyLarge, color = colors.ink2)
        Text("Coming soon.", style = MaterialTheme.typography.bodyMedium, color = colors.ink2)
        extra()
    }
}
