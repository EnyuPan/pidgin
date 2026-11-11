package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.ShareResult
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendUiState
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun LetterDeskScreen(
    state: LetterUiState,
    onWriteLetter: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLetter: (Letter) -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    val colors = PidginTheme.colors
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Desk, onTabSelected) }) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                "${now.date.dayOfWeek.name.lowercase().replaceFirstChar(Char::uppercase)}, " +
                    "${now.date.month.name.lowercase().replaceFirstChar(Char::uppercase)} " +
                    "${now.date.day}",
                style = PidginTheme.script.date,
                color = colors.ink
            )
            Spacer(Modifier.height(14.dp))
            Text("Your letters", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            PidginButton("Write a letter", onClick = onWriteLetter)
            OutlinedButton(onClick = onRefresh, enabled = !state.refreshing) {
                Text(if (state.refreshing) "Checking for letters..." else "Refresh")
            }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            Rule()
            LetterSection(
                title = "In flight",
                letters = state.inFlight,
                emptyText = if (state.loading) "Loading your letters..." else "No pigeons out."
            ) { letter ->
                Text(
                    "To ${letter.recipientName}, ${letter.destination.name} · " +
                        "arrives ${letter.arrivesAt.toLocalDateTime(TimeZone.currentSystemDefault())}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink
                )
            }
            LetterSection(
                title = "Received",
                letters = state.received,
                emptyText = if (state.loading) "Loading your letters..." else "Nothing has landed yet."
            ) { letter ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (letter.isUnread) colors.paper2 else colors.paper
                        )
                        .clickable(role = Role.Button) { onOpenLetter(letter) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (letter.isUnread) {
                        Text(
                            "UNREAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.seal
                        )
                    }
                    Text(
                        "From ${letter.senderName}, ${letter.origin.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Text(
                        letter.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LetterDetailScreen(
    letter: Letter?,
    state: LetterUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onExport: (Letter) -> ShareResult = { ShareResult.Shared }
) {
    var exportNote by remember { mutableStateOf<String?>(null) }
    PaperScreen {
        TextAction("Back to the Desk", onClick = onBack)
        if (letter == null) {
            Text("This letter is no longer available.", style = MaterialTheme.typography.bodyLarge)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "A letter from ${letter.senderName}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PidginTheme.colors.ink
                )
                Text(
                    "${letter.origin.name} · " +
                        letter.writtenAt.toLocalDateTime(TimeZone.currentSystemDefault()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PidginTheme.colors.ink2
                )
                Rule()
                Text(
                    letter.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PidginTheme.colors.ink,
                    modifier = Modifier.fillMaxWidth()
                )
                Rule()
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
                exportNote?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PidginTheme.colors.ink2
                    )
                }
                state.readMessage
                    ?.takeIf { state.readMessageLetterId == letter.id }
                    ?.let { message ->
                        Text(
                            message,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = { onMarkRead(letter.id) },
                            enabled = letter.id !in state.markingReadIds
                        ) {
                            Text(
                                if (letter.id in state.markingReadIds) {
                                    "Marking as read..."
                                } else {
                                    "Retry marking as read"
                                }
                            )
                        }
                    }
            }
        }
    }
}

@Composable
private fun LetterSection(
    title: String,
    letters: List<Letter>,
    emptyText: String,
    row: @Composable (Letter) -> Unit
) {
    Spacer(Modifier.height(18.dp))
    Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
    Spacer(Modifier.height(8.dp))
    if (letters.isEmpty()) {
        Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = PidginTheme.colors.ink2)
    } else {
        letters.forEach { letter ->
            Column {
                row(letter)
                Spacer(Modifier.height(12.dp))
                Rule()
            }
        }
    }
}

@Composable
fun WriteLetterScreen(
    state: LetterUiState,
    friends: FriendUiState,
    onRefreshFriends: () -> Unit,
    onBack: () -> Unit,
    onSend: (String, String, Place, Place) -> Unit,
    onSearchRecipients: (String) -> Unit = {},
    onClearRecipientMatches: () -> Unit = {},
    onExport: (String) -> ShareResult = { ShareResult.Shared },
    onSendToSky: (String, Place) -> Unit = { _, _ -> },
    sendingToSky: Boolean = false,
    skyMessage: String? = null,
    initialBody: String = ""
) {
    var exportNote by remember { mutableStateOf<String?>(null) }
    var recipientHandle by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf(initialBody) }
    var originId by rememberSaveable { mutableStateOf(letterPlaces.first().id) }
    var destinationId by rememberSaveable { mutableStateOf(letterPlaces.first().id) }
    val origin = letterPlaces.first { it.id == originId }
    val destination = letterPlaces.first { it.id == destinationId }

    LaunchedEffect(state.sentLetterId) {
        if (state.sentLetterId != null) onBack()
    }

    PaperScreen {
        TextAction("Back to the Desk", onClick = onBack)
        Text("Write a letter", style = MaterialTheme.typography.headlineMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = recipientHandle,
                onValueChange = {
                    recipientHandle = it
                    onSearchRecipients(it)
                },
                label = { Text("Recipient's username") },
                prefix = { Text("@") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FriendPicker(
                state = friends,
                onSelect = {
                    recipientHandle = it.handle
                    onClearRecipientMatches()
                }
            )
        }
        RecipientMatches(
            matches = state.recipientMatches,
            typed = recipientHandle,
            onSelect = {
                recipientHandle = it.handle
                onClearRecipientMatches()
            }
        )
        if (friends.message != null) {
            Text(friends.message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRefreshFriends, enabled = !friends.loading) {
                Text(if (friends.loading) "Loading..." else "Retry loading friends")
            }
        }
        PlacePicker("From", origin, onSelect = { originId = it.id })
        PlacePicker("To", destination, onSelect = { destinationId = it.id })
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Your letter") },
            modifier = Modifier.fillMaxWidth().weight(1f),
            minLines = 5
        )
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        skyMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        exportNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = PidginTheme.colors.ink2)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PidginButton(
                text = if (state.sending) "Sending..." else "Send by pigeon",
                onClick = { onSend(recipientHandle, body, origin, destination) },
                enabled = !state.sending && recipientHandle.isNotBlank() && body.isNotBlank()
            )
            PidginButton(
                text = "Export",
                style = PidginButtonStyle.Outlined,
                onClick = {
                    exportNote = when (onExport(body)) {
                        ShareResult.Shared -> null
                        ShareResult.CopiedToClipboard ->
                            "Copied to your clipboard. Paste it anywhere."
                    }
                },
                enabled = body.isNotBlank()
            )
        }
        // Or make it a skywriting: public over the chosen origin, for anyone on the Sky map.
        PidginButton(
            text = if (sendingToSky) "Sending to the sky..." else "Send to the sky",
            style = PidginButtonStyle.Outlined,
            onClick = { onSendToSky(body, origin) },
            enabled = !sendingToSky && body.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Usernames matching what was typed so far. Hidden once the field holds an exact match, so
 * the list falls away as soon as a recipient is settled.
 */
@Composable
private fun RecipientMatches(matches: List<Profile>, typed: String, onSelect: (Profile) -> Unit) {
    val typedHandle = typed.trim().removePrefix("@").lowercase()
    val open = matches.filterNot { it.handle == typedHandle }
    if (typedHandle.isEmpty() || open.isEmpty()) return
    Column {
        open.forEach { profile ->
            Text(
                "${profile.displayName} (@${profile.handle})",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onSelect(profile) }
                    .padding(vertical = 8.dp)
            )
            Rule()
        }
    }
}

@Composable
private fun FriendPicker(
    state: FriendUiState,
    onSelect: (Profile) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = state.friends.isNotEmpty() && !state.loading
        ) {
            Text(
                when {
                    state.loading -> "Loading..."
                    state.friends.isEmpty() -> "No friends"
                    else -> "Friends"
                }
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.friends.forEach { friend ->
                DropdownMenuItem(
                    text = { Text("${friend.displayName} (@${friend.handle})") },
                    onClick = {
                        onSelect(friend)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PlacePicker(label: String, selected: Place, onSelect: (Place) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text("$label: ${selected.name}, ${selected.country}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            letterPlaces.forEach { place ->
                DropdownMenuItem(
                    text = { Text("${place.name}, ${place.country}") },
                    onClick = {
                        onSelect(place)
                        expanded = false
                    }
                )
            }
        }
    }
}
