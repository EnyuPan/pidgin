package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ShareResult
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.letter.flightProgress
import ca.uwaterloo.cs346.pidgin.ui.components.FlightProgressBar
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Postmark
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.components.ruledPaper
import ca.uwaterloo.cs346.pidgin.ui.format.DeskFormats
import ca.uwaterloo.cs346.pidgin.ui.format.LetterTimeFormats
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The Desk (docs/wire-vellum.png, screen 2): today's date in script, a greeting, then
 * what's flying and what's landed. Unopened letters keep their seal.
 */
@Composable
fun LetterDeskScreen(
    state: LetterUiState,
    greetingName: String,
    onWriteLetter: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLetter: (Letter) -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    val now = Clock.System.now()
    val local = now.toLocalDateTime(TimeZone.currentSystemDefault())
    val colors = PidginTheme.colors
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Desk, onTabSelected) }) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                DeskFormats.scriptDate(local.date),
                style = PidginTheme.script.date,
                color = colors.ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${DeskFormats.greeting(local.time)}, $greetingName.",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Spacer(Modifier.height(16.dp))
            PidginButton("Write a letter", onClick = onWriteLetter, enabled = state.canWriteLetter)
            if (!state.canWriteLetter) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "All your pigeons are in flight. Wait for them to return.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink2
                )
            }
            TextAction(
                if (state.refreshing) "Watching the skies..." else "Look to the skies",
                onClick = { if (!state.refreshing) onRefresh() }
            )
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            LetterSection(
                title = "In flight",
                letters = state.inFlight,
                emptyText = if (state.loading) "Fetching your letters..." else "No pigeons out.",
                headerExtra = DeskFormats.remainingPigeons(state.remainingPigeons)
            ) { letter ->
                InFlightRow(letter, now)
            }
            LetterSection(
                title = "Received",
                letters = state.received,
                emptyText = if (state.loading) "Fetching your letters..." else "Nothing has landed."
            ) { letter ->
                ReceivedRow(letter, now, onOpen = { onOpenLetter(letter) })
            }
        }
    }
}

@Composable
private fun InFlightRow(letter: Letter, now: kotlin.time.Instant) {
    val colors = PidginTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "To ${letter.recipientName}, ${letter.destination.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Text(
                    LetterTimeFormats.lands(now, letter.arrivesAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink2
                )
            }
            Text(
                "In flight",
                style = MaterialTheme.typography.labelSmall,
                color = colors.ink2,
                modifier = Modifier
                    .border(1.dp, colors.rule, MaterialTheme.shapes.extraLarge)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
        val progress = flightProgress(letter.sentAt, letter.arrivesAt, now).toFloat()
        FlightProgressBar(
            progress = progress,
            modifier = Modifier.fillMaxWidth().height(20.dp),
            pigeonSize = 18.dp
        )
    }
}

@Composable
private fun ReceivedRow(letter: Letter, now: kotlin.time.Instant, onOpen: () -> Unit) {
    val colors = PidginTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "From ${letter.senderName}, ${letter.origin.name}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                if (letter.isUnread) {
                    "${LetterTimeFormats.landed(now, letter.arrivesAt)}. Unopened."
                } else {
                    letter.body.lineSequence().firstOrNull { it.isNotBlank() } ?: ""
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Unopened letters keep their wax seal.
        if (letter.isUnread) {
            WaxSeal(letter.senderName, size = 36.dp)
        }
    }
}

@Composable
private fun LetterSection(
    title: String,
    letters: List<Letter>,
    emptyText: String,
    headerExtra: String? = null,
    row: @Composable (Letter) -> Unit
) {
    Spacer(Modifier.height(18.dp))
    if (headerExtra != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
            Text(
                headerExtra,
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2
            )
        }
    } else {
        Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
    }
    Spacer(Modifier.height(8.dp))
    if (letters.isEmpty()) {
        Text(
            emptyText,
            style = MaterialTheme.typography.bodyMedium,
            color = PidginTheme.colors.ink2
        )
    } else {
        letters.forEach { letter ->
            Column {
                row(letter)
                Spacer(Modifier.height(12.dp))
                Rule()
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Reading a landed letter (docs/wire-vellum.png, screen 8): the same ruled paper it was
 * written on, a postmark, and reply as the first action.
 */
@Composable
fun LetterDetailScreen(
    letter: Letter?,
    state: LetterUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onWriteBack: (Letter) -> Unit,
    onExport: (Letter) -> ShareResult = { ShareResult.Shared }
) {
    var exportNote by remember { mutableStateOf<String?>(null) }
    val colors = PidginTheme.colors
    PaperScreen {
        if (letter == null) {
            TextAction("Back", onClick = onBack)
            Text("This letter is no longer available.", style = MaterialTheme.typography.bodyLarge)
            return@PaperScreen
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            TextAction("Back", onClick = onBack)
            Postmark(
                lines = listOf(
                    "Written",
                    DeskFormats.stampDate(
                        letter.writtenAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
                    ),
                    letter.origin.name
                )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .ruledPaper()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                letter.body,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
                modifier = Modifier.fillMaxWidth()
            )
        }
        exportNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.ink2)
        }
        state.readMessage
            ?.takeIf { state.readMessageLetterId == letter.id }
            ?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error)
                TextAction(
                    if (letter.id in state.markingReadIds) {
                        "Marking as read..."
                    } else {
                        "Retry marking as read"
                    },
                    onClick = { if (letter.id !in state.markingReadIds) onMarkRead(letter.id) }
                )
            }
        TextAction(
            "Share this letter",
            onClick = {
                exportNote = when (onExport(letter)) {
                    ShareResult.Shared -> null
                    ShareResult.CopiedToClipboard ->
                        "Copied to your clipboard. Paste it anywhere."
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PidginButton(
                "Keep",
                onClick = onBack,
                style = PidginButtonStyle.Outlined,
                modifier = Modifier.weight(1f)
            )
            PidginButton(
                "Write back",
                onClick = { onWriteBack(letter) },
                enabled = state.canWriteLetter,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Writing (docs/wire-vellum.png, screen 3): the paper is the whole screen. The date stamps
 * itself at the top; tools sit above, out of the way. Addressing happens at sealing time.
 */
@Composable
fun WriteLetterScreen(
    onClose: () -> Unit,
    onChooseTemplate: () -> Unit,
    onExport: (String) -> ShareResult,
    onSeal: (String) -> Unit,
    initialBody: String = ""
) {
    var body by rememberSaveable { mutableStateOf(initialBody) }
    var exportNote by remember { mutableStateOf<String?>(null) }
    val colors = PidginTheme.colors
    val stamp = remember {
        LetterTemplate.stamp(Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()))
    }
    PaperScreen(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextAction("Close", onClick = onClose)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                TextAction("Template", onClick = onChooseTemplate)
                TextAction(
                    "Export",
                    onClick = {
                        if (body.isNotBlank()) {
                            exportNote = when (onExport(body)) {
                                ShareResult.Shared -> null
                                ShareResult.CopiedToClipboard -> "Copied to your clipboard."
                            }
                        }
                    }
                )
            }
        }
        // The date stamps itself at the head of the paper.
        Box(
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.rule).padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                stamp,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                textAlign = TextAlign.Center
            )
        }
        BasicTextField(
            value = body,
            onValueChange = { body = it },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.ink),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .ruledPaper(MaterialTheme.typography.bodyLarge.lineHeight)
        ) { innerTextField ->
            Box(Modifier.fillMaxSize()) { innerTextField() }
        }
        exportNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.ink2)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                LetterTimeFormats.wordCount(body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink2
            )
            PidginButton(
                "Seal this letter",
                onClick = { onSeal(body) },
                enabled = body.isNotBlank()
            )
        }
    }
}
