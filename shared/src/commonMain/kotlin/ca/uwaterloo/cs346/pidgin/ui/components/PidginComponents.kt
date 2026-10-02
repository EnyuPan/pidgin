package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

enum class PidginButtonStyle { Filled, Outlined, Seal }

/** The pill-shaped buttons from the wireframes. */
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
    }
}

/** A small text action such as "Back" or "Close". */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = if (enabled) PidginTheme.colors.ink2 else PidginTheme.colors.rule,
        modifier = modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp)
    )
}

/** A red wax seal stamped with someone's initial. */
@Composable
fun WaxSeal(initial: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val colors = PidginTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .background(colors.seal, CircleShape)
            .border(size / 11, Color.White.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(1).uppercase(),
            color = colors.onSeal,
            style = TextStyle(
                fontFamily = PidginTheme.script.family,
                fontSize = (size.value * 0.55f).sp
            )
        )
    }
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

@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, emphasized: Boolean = false) {
    val colors = PidginTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (emphasized) colors.ink else colors.ink2,
        modifier = modifier
            .border(1.dp, if (emphasized) colors.ink else colors.rule, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

/** The text line height used on lined paper, so writing sits on the ruled lines. */
val PaperLineHeight = 30.sp

/**
 * A sheet of lined writing paper that scrolls with its contents, so the ruled lines
 * stay under the words. Text inside should use [PaperLineHeight].
 */
@Composable
fun LinedPaper(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = PidginTheme.colors
    val lineSpacing = with(LocalDensity.current) { PaperLineHeight.toDp() }
    val topPadding = 12.dp
    val shape = RoundedCornerShape(6.dp)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(colors.paper2)
            .border(1.dp, colors.rule, shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // After verticalScroll, so the content (and its lines) fills the page.
                .heightIn(min = maxHeight)
                .drawBehind {
                    val step = lineSpacing.toPx()
                    var y = topPadding.toPx() + step
                    while (y < size.height) {
                        drawLine(
                            colors.rule,
                            Offset(0f, y),
                            Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += step
                    }
                }
                .padding(start = 18.dp, end = 18.dp, top = topPadding, bottom = lineSpacing),
            content = content
        )
    }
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

/** A form field drawn as a label and value over a ruled line, like the wireframes. */
@Composable
fun UnderlineField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helper: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions =
        KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
) {
    val colors = PidginTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = colors.ink2)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                keyboardOptions = keyboardOptions,
                textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.rule
                        )
                    }
                    inner()
                }
            )
        }
        Rule()
        if (helper != null) {
            Text(
                helper,
                style = MaterialTheme.typography.labelSmall,
                color = colors.ink2,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Picks a city from a list, drawn in the same underlined style as [UnderlineField]. */
@Composable
fun PlacePicker(
    label: String,
    selected: Place?,
    places: List<Place>,
    onSelect: (Place) -> Unit,
    modifier: Modifier = Modifier,
    helper: String? = null
) {
    val colors = PidginTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .padding(vertical = 8.dp)
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = colors.ink2)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = selected?.let { "${it.name}, ${it.country}" } ?: "Choose a city",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected == null) colors.rule else colors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text("▾", color = colors.ink2)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(colors.paper)
                    .heightIn(max = 360.dp)
            ) {
                places.forEach { place ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${place.name}, ${place.country}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        onClick = {
                            onSelect(place)
                            expanded = false
                        }
                    )
                }
            }
        }
        Rule()
        if (helper != null) {
            Text(
                helper,
                style = MaterialTheme.typography.labelSmall,
                color = colors.ink2,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** One choice in a list of options, outlined in ink when selected. */
@Composable
fun OptionRow(
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PidginTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, if (selected) colors.ink else colors.rule, RoundedCornerShape(8.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            detail,
            style = MaterialTheme.typography.labelSmall,
            color = colors.ink2,
            textAlign = TextAlign.End
        )
    }
}

/** A letter in a list: who and where, a line about its status, and an optional badge. */
@Composable
fun LetterRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 11.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = PidginTheme.colors.ink2
            )
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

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

/** A postmark stamp, slightly rotated, as on the reading screen. */
@Composable
fun Postmark(lines: List<String>, modifier: Modifier = Modifier) {
    val colors = PidginTheme.colors
    Column(
        modifier = modifier
            .border(1.dp, colors.accent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        lines.forEach {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview
@Composable
private fun ComponentsPreview() {
    PidginTheme {
        Column(
            Modifier
                .background(PidginTheme.colors.paper)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PidginButton("Write a letter", onClick = {})
            PidginButton("Seal this letter", onClick = {}, style = PidginButtonStyle.Outlined)
            PidginButton("Seal with wax", onClick = {}, style = PidginButtonStyle.Seal)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WaxSeal("D")
                StatusPill("In flight")
            }
            PidginBottomBar(selected = Tab.Desk, onSelect = {})
        }
    }
}
