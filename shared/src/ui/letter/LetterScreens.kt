package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ShareResult
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.letter.SkywritingQuote
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.letter.flightProgress
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.ui.components.FlightProgressBar
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Postmark
import ca.uwaterloo.cs346.pidgin.ui.components.StationerySheet
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.TextActionEmphasis
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.components.stationeryLook
import ca.uwaterloo.cs346.pidgin.ui.format.DeskFormats
import ca.uwaterloo.cs346.pidgin.ui.format.LetterTimeFormats
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.voice.DictatePanel
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceMemoLine
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceTrack
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceUiState
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceViewModel
import kotlin.math.floor
import kotlin.math.max
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The Desk (docs/wire-vellum.png, screen 2): today's date in script, a greeting, then
 * what's flying and what's landed. Letters in flight are journey lines with a pigeon on
 * them; letters that landed are a grid of envelopes, unopened ones still sealed.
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
    val spacing = PidginTheme.spacing
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Desk, onTabSelected) }) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.s),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        DeskFormats.scriptDate(local.date),
                        style = PidginTheme.script.date,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    TextAction(
                        if (state.refreshing) "Checking..." else "Check for letters",
                        onClick = onRefresh,
                        enabled = !state.refreshing
                    )
                }
                Spacer(Modifier.height(spacing.s))
                Text(
                    "${DeskFormats.greeting(local.time)}, $greetingName.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                Spacer(Modifier.height(spacing.l))
                PidginButton(
                    "Write a letter",
                    onClick = onWriteLetter,
                    enabled = state.canWriteLetter
                )
                if (!state.canWriteLetter) {
                    Spacer(Modifier.height(spacing.s))
                    Text(
                        "All your pigeons are in flight. Wait for them to return.",
                        style = PidginTheme.meta
                    )
                }
                state.message?.let {
                    Spacer(Modifier.height(spacing.m))
                    Text(it, color = colors.sealInk)
                }
            }
            LetterSection(
                title = "In flight",
                trailing = DeskFormats.remainingPigeons(state.remainingPigeons),
                isEmpty = state.inFlight.isEmpty(),
                emptyText = if (state.loading) {
                    "Fetching your letters..."
                } else {
                    "No pigeons out. Write a letter and one will set off."
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.l)) {
                    val textMeasurer = rememberTextMeasurer()
                    val metaStyle = PidginTheme.meta
                    val density = LocalDensity.current

                    // One slot width per side, shared by every journey, so the lines line up.
                    fun slot(labels: List<String>): Dp = with(density) {
                        val widest = labels.maxOfOrNull {
                            textMeasurer.measure(it, metaStyle, maxLines = 1).size.width
                        } ?: 0
                        widest.toDp().coerceAtMost(MAX_CITY_SLOT)
                    }
                    val originSlot = slot(state.inFlight.map { it.origin.name })
                    val destinationSlot = slot(state.inFlight.map { it.destination.name })
                    state.inFlight.forEach { JourneyLine(it, now, originSlot, destinationSlot) }
                }
            }
            LetterSection(
                title = "Received",
                isEmpty = state.received.isEmpty(),
                emptyText = if (state.loading) {
                    "Fetching your letters..."
                } else {
                    "Nothing has landed yet."
                }
            ) {
                // Unopened letters first; each group keeps its own order.
                val ordered = state.received.sortedBy { !it.isUnread }
                EnvelopeGrid(ordered, now, onOpenLetter)
            }
        }
    }
}

private val MAX_CITY_SLOT = 120.dp

/** One journey: origin and destination on a line, with the pigeon at the progress point. */
@Composable
private fun JourneyLine(letter: Letter, now: Instant, originSlot: Dp, destinationSlot: Dp) {
    val colors = PidginTheme.colors
    val lands = LetterTimeFormats.lands(now, letter.arrivesAt)
    val progress = flightProgress(letter.sentAt, letter.arrivesAt, now).toFloat()
    val landsText = lands.replaceFirstChar { it.lowercase() }
    val description = "Letter to ${letter.recipientName}, " +
        "${letter.origin.name} to ${letter.destination.name}, $landsText"
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = description
        },
        verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.xs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                letter.origin.name,
                style = PidginTheme.meta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.width(originSlot)
            )
            FlightProgressBar(
                progress = progress,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .padding(horizontal = PidginTheme.spacing.s),
                pigeonSize = 18.dp
            )
            Text(
                letter.destination.name,
                style = PidginTheme.meta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(destinationSlot)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "To ${letter.recipientName}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(PidginTheme.spacing.s))
            Text(lands, style = PidginTheme.meta, maxLines = 1)
        }
    }
}

/** Columns of equal tiles: as many 200dp tiles (plus gaps) as fit, at least one. */
private const val TILE_MIN_WIDTH_DP = 200

@Composable
private fun EnvelopeGrid(letters: List<Letter>, now: Instant, onOpen: (Letter) -> Unit) {
    val gap = PidginTheme.spacing.l
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = max(1, floor((maxWidth + gap) / (TILE_MIN_WIDTH_DP.dp + gap)).toInt())
        val tileWidth = (maxWidth - gap * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            letters.chunked(columns).forEach { rowLetters ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    rowLetters.forEach { letter ->
                        EnvelopeTile(
                            letter,
                            now,
                            Modifier.width(tileWidth),
                            compact = columns == 1
                        ) { onOpen(letter) }
                    }
                }
            }
        }
    }
}

/**
 * A received letter drawn as an envelope: flap lines to a point, a wax seal on the point
 * while unopened, and the sender's address in the bottom-left corner.
 */
@Composable
private fun EnvelopeTile(
    letter: Letter,
    now: Instant,
    modifier: Modifier,
    compact: Boolean,
    onOpen: () -> Unit
) {
    val colors = PidginTheme.colors
    val shape = RoundedCornerShape(6.dp)
    val unread = letter.isUnread
    val status = if (unread) "unopened" else "opened"
    val snippet = letter.body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val flapAlpha = if (unread) 0.7f else 0.35f
    // The short phone envelope has less room, so its flap point sits higher and its seal is smaller.
    val flapPoint = if (compact) 0.3f else 0.34f
    val sealSize = if (compact) 28.dp else 34.dp
    Box(
        modifier = modifier
            // A single column (phones) gets a short, wide envelope instead of a tall one.
            .then(
                if (compact) {
                    Modifier.height(132.dp)
                } else {
                    Modifier.heightIn(min = 150.dp).aspectRatio(1.6f)
                }
            )
            .clip(shape)
            .background(colors.paper2)
            .border(1.dp, colors.ink2.copy(alpha = 0.5f), shape)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics {
                contentDescription =
                    "Letter from ${letter.senderName}, ${letter.origin.name}, $status"
            }
            .drawBehind {
                val point = Offset(size.width / 2, size.height * flapPoint)
                val stroke = 1.dp.toPx()
                val line = colors.ink2.copy(alpha = flapAlpha)
                drawLine(line, Offset(0f, 0f), point, stroke)
                drawLine(line, Offset(size.width, 0f), point, stroke)
            }
    ) {
        if (unread) {
            // The seal sits on the flap point, at the flap point: the tile's top part is
            // a box whose bottom edge is the point, and the seal hangs half its size below it.
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(flapPoint).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    WaxSeal(
                        letter.senderName,
                        size = sealSize,
                        modifier = Modifier.offset(y = sealSize / 2)
                    )
                }
                Spacer(Modifier.weight(1f - flapPoint))
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(
                horizontal = PidginTheme.spacing.m,
                vertical = PidginTheme.spacing.s
            )
        ) {
            Text(
                letter.senderName,
                style = PidginTheme.script.stamp,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                letter.origin.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (unread) LetterTimeFormats.landed(now, letter.arrivesAt) else snippet,
                style = PidginTheme.meta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LetterSection(
    title: String,
    isEmpty: Boolean,
    trailing: String? = null,
    emptyText: String,
    content: @Composable () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
            if (trailing != null) Text(trailing, style = PidginTheme.meta)
        }
        Spacer(Modifier.height(PidginTheme.spacing.m))
        if (isEmpty) Text(emptyText, style = PidginTheme.meta) else content()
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
    onExport: (Letter) -> ShareResult = { ShareResult.Shared },
    voice: VoiceUiState = VoiceUiState(),
    onPlayVoice: (EnclosedVoiceMemo) -> Unit = {},
    onStopVoice: () -> Unit = {}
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
        // Written from the Sky: show which of the reader's skywritings it answers.
        letter.inReplyTo?.let { quote ->
            SkywritingQuoteLine(quote)
        }
        // A voice memo came in the envelope: their voice, before (or after) their words.
        letter.voiceMemo?.let { memo ->
            VoiceMemoLine(
                label = "${letter.senderName}'s voice",
                durationMillis = memo.durationMillis,
                playing = voice.playing == VoiceTrack.Received(memo.path),
                onPlay = { onPlayVoice(memo) },
                onStop = onStopVoice
            )
            voice.message?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        // The letter is read on the stationery it was written on.
        StationerySheet(letter.stationery, modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Text(
                    letter.body,
                    style = stationeryLook(letter.stationery).textStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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

/** "In reply to your skywriting over Toronto", with the skywriting quoted beneath. */
@Composable
private fun SkywritingQuoteLine(quote: SkywritingQuote) {
    val colors = PidginTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.rule)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "In reply to your skywriting over ${quote.placeName}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.seal
        )
        Text(
            "“${quote.body}”",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = colors.ink2,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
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
    onSeal: (String, Stationery) -> Unit,
    voice: VoiceViewModel,
    initialBody: String = "",
    initialStationery: Stationery = Stationery.Default,
    /** "Anjali's skywriting over Kochi" when writing back from the Sky. */
    replyingTo: String? = null
) {
    var body by rememberSaveable { mutableStateOf(initialBody) }
    // Kept as two enums so they survive rotation (rememberSaveable can store enums).
    var paper by rememberSaveable { mutableStateOf(initialStationery.paper) }
    var font by rememberSaveable { mutableStateOf(initialStationery.font) }
    val stationery = Stationery(paper, font)
    var choosingStationery by rememberSaveable { mutableStateOf(false) }
    var dictating by rememberSaveable { mutableStateOf(false) }
    val voiceState by voice.state.collectAsStateWithLifecycle()
    // Words written out from a recording join the letter once, after what is already there.
    LaunchedEffect(voiceState.draft) {
        voiceState.draft?.let { draft ->
            body = if (body.isBlank()) draft else body.trimEnd() + "\n\n" + draft
            voice.draftUsed()
            dictating = false
        }
    }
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
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TextAction("Template", onClick = onChooseTemplate)
                TextAction(
                    if (choosingStationery) "Done" else "Stationery",
                    onClick = {
                        choosingStationery = !choosingStationery
                        dictating = false
                    }
                )
                TextAction(
                    if (dictating) "Done" else "Dictate",
                    onClick = {
                        dictating = !dictating
                        choosingStationery = false
                    },
                    // Closing while the microphone listens would leave it running unseen.
                    enabled = !voiceState.recording
                )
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
        replyingTo?.let {
            Text(
                "In reply to $it",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = colors.ink2
            )
        }
        if (choosingStationery) {
            StationeryChooser(stationery) { chosen ->
                paper = chosen.paper
                font = chosen.font
            }
        }
        if (dictating) {
            DictatePanel(
                state = voiceState,
                onStartRecording = voice::startRecording,
                onStopRecording = voice::stopRecording,
                onDictate = voice::dictate,
                onEnclose = {
                    voice.enclose()
                    dictating = false
                },
                onDiscard = voice::discardRecording,
                onPlayRecorded = voice::playRecorded,
                onStopPlaying = voice::stopPlaying
            )
        }
        val look = stationeryLook(stationery)
        StationerySheet(stationery, modifier = Modifier.fillMaxWidth().weight(1f)) {
            BasicTextField(
                value = body,
                onValueChange = { body = it },
                textStyle = look.textStyle,
                cursorBrush = SolidColor(look.ink),
                modifier = Modifier.fillMaxSize()
            ) { innerTextField ->
                Box(Modifier.fillMaxSize()) { innerTextField() }
            }
        }
        voiceState.enclosed?.let { memo ->
            VoiceMemoLine(
                label = "Enclosed: your voice",
                durationMillis = memo.durationMillis,
                playing = voiceState.playing == VoiceTrack.Enclosed,
                onPlay = voice::playEnclosed,
                onStop = voice::stopPlaying,
                trailing = {
                    TextAction(
                        "Remove",
                        onClick = voice::removeEnclosed,
                        emphasis = TextActionEmphasis.Destructive
                    )
                }
            )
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
                onClick = {
                    voice.stopPlaying()
                    onSeal(body, stationery)
                },
                enabled = body.isNotBlank() && !voiceState.busy
            )
        }
    }
}
