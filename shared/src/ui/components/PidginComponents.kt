package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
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
    val shape = PidginTheme.shapes.pill
    val padding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
    val label: @Composable () -> Unit = {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
    when (style) {
        PidginButtonStyle.Filled -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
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
            shape = shape,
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
            shape = shape,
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

/** How loudly a [TextAction] speaks. */
enum class TextActionEmphasis { Quiet, Strong, Destructive }

/** A small text action such as "Back" or "Edit". Prefer it to a button for anything minor. */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasis: TextActionEmphasis = TextActionEmphasis.Quiet,
    enabled: Boolean = true
) {
    val colors = PidginTheme.colors
    val color = when (emphasis) {
        TextActionEmphasis.Quiet -> colors.ink2
        TextActionEmphasis.Strong -> colors.ink
        TextActionEmphasis.Destructive -> colors.sealInk
    }
    val style = if (emphasis == TextActionEmphasis.Strong) {
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
    } else {
        MaterialTheme.typography.labelMedium
    }
    Text(
        text = text,
        style = style,
        color = if (enabled) color else color.copy(alpha = 0.5f),
        modifier = modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = PidginTheme.spacing.s)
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
 * The frame every screen sits in: paper across the whole window, room for the status bar,
 * and side margins that widen on a big window (desktop) so the text doesn't touch the edges.
 * [bottomBar] sits under the content, outside the margins.
 */
@Composable
fun PaperScreen(
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(14.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = PidginTheme.spacing
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(PidginTheme.colors.paper)
            .statusBarsPadding()
    ) {
        val horizontalMargin = if (maxWidth >= spacing.wideBreakpoint) {
            spacing.screenHorizontalWide
        } else {
            spacing.screenHorizontal
        }
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (bottomBar == null) Modifier.navigationBarsPadding() else Modifier)
                    .imePadding()
                    .padding(horizontal = horizontalMargin, vertical = spacing.screenVertical),
                verticalArrangement = verticalArrangement,
                horizontalAlignment = horizontalAlignment,
                content = content
            )
            bottomBar?.invoke()
        }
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
                .padding(top = PidginTheme.spacing.m, bottom = PidginTheme.spacing.m),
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
                        .clip(PidginTheme.shapes.pill)
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .padding(
                            horizontal = PidginTheme.spacing.l,
                            vertical = PidginTheme.spacing.s
                        )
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

/**
 * A field that looks like writing on ruled paper: no box, one underline that is a rule
 * when idle and ink when focused. The [label] sits above the line, [supportingText] beneath.
 */
@Composable
fun PidginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    prefix: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val colors = PidginTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val textStyle = MaterialTheme.typography.bodyLarge
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.s)) {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.ink2)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            textStyle = textStyle.copy(color = if (enabled) colors.ink else colors.ink2),
            cursorBrush = SolidColor(colors.ink),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth()
        ) { inner ->
            Row {
                if (prefix != null) Text(prefix, style = textStyle, color = colors.ink2)
                Box(Modifier.weight(1f)) { inner() }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (focused) colors.ink else colors.rule)
        )
        if (supportingText != null) {
            Text(supportingText, style = MaterialTheme.typography.labelSmall, color = colors.ink2)
        }
    }
}
