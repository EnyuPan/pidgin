package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.theme.ThemePreference
import ca.uwaterloo.cs346.pidgin.ui.theme.ThemeState

/*
 * The building blocks of the wireframes (docs/wire-vellum.png). Screens use these instead
 * of plain Material components so every screen keeps the same paper-and-ink look.
 */

enum class PidginButtonStyle { Filled, Outlined, Seal }

/** The pill-shaped buttons from the wireframes, e.g. "Write a letter". */
@Composable
fun PidginButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PidginButtonStyle = PidginButtonStyle.Filled,
    enabled: Boolean = true
) {
    val colors = PidginTheme.colors
    val padding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
    val label: @Composable () -> Unit = {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
    when (style) {
        PidginButtonStyle.Filled -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.ink,
                contentColor = colors.paper,
                disabledContainerColor = colors.rule,
                disabledContentColor = colors.ink2
            )
        ) { label() }

        PidginButtonStyle.Outlined -> OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = padding,
            border = BorderStroke(1.dp, if (enabled) colors.ink else colors.rule),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.ink,
                disabledContentColor = colors.ink2
            )
        ) { label() }

        // The wax-red button for the one sealing moment (wireframe screen 5).
        PidginButtonStyle.Seal -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.seal,
                contentColor = colors.onSeal,
                disabledContainerColor = colors.rule,
                disabledContentColor = colors.ink2
            )
        ) { label() }
    }
}

/** A small text action such as "Back" or "Close". */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = PidginTheme.colors.ink2,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp)
    )
}

/** A thin horizontal line in the rule colour. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PidginTheme.colors.rule)
    )
}

/**
 * The frame every screen sits in: paper background, room for the status bar, and the
 * standard side margins. [bottomBar] sits under the content, outside the margins.
 */
@Composable
fun PaperScreen(
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(14.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxSize()
            .background(PidginTheme.colors.paper)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (bottomBar == null) Modifier.navigationBarsPadding() else Modifier)
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content
        )
        bottomBar?.invoke()
    }
}

/**
 * The palette chips from the wireframes' corner: Vellum or Midnight, with the system
 * deciding until a choice is made. Tapping the selected chip hands it back to the system.
 */
@Composable
fun ThemeChips(modifier: Modifier = Modifier) {
    val colors = PidginTheme.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(ThemePreference.Vellum, ThemePreference.Midnight).forEach { choice ->
            val selected = ThemeState.preference == choice
            Text(
                text = choice.name,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) colors.paper else colors.ink2,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.ink else colors.paper2)
                    .clickable(role = Role.Button) {
                        ThemeState.preference =
                            if (selected) ThemePreference.System else choice
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

/** The three main screens, reached from the bottom bar. */
enum class Tab(val label: String) { Desk("Desk"), Sky("Sky"), Dovecote("Dovecote") }

/** The bottom navigation between the three main screens. */
@Composable
fun PidginBottomBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val colors = PidginTheme.colors
    Column(modifier.navigationBarsPadding()) {
        Rule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) colors.ink else colors.ink2,
                    modifier = Modifier
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        // The selected tab is underlined in ink, as in the wireframes.
                        .drawBehind {
                            if (isSelected) {
                                val y = size.height + 1.dp.toPx()
                                drawLine(
                                    colors.ink,
                                    Offset(0f, y),
                                    Offset(size.width, y),
                                    1.dp.toPx()
                                )
                            }
                        }
                )
            }
        }
    }
}
