package ca.uwaterloo.cs346.pidgin.ui.letter

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.letter.pigeonFlightTime
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.format.LetterTimeFormats
import ca.uwaterloo.cs346.pidgin.ui.format.VoiceFormats
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendUiState
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * Seal and send (docs/wire-vellum.png, screen 5): address the letter, see when it will
 * land, then press the wax. The seal is the one moment of colour, and sealing plays as a
 * wax stamp pressing down.
 */
@Composable
fun SealLetterScreen(
    state: LetterUiState,
    friends: FriendUiState,
    senderName: String,
    onBack: () -> Unit,
    onRefreshFriends: () -> Unit,
    onSearchRecipients: (String) -> Unit,
    onClearRecipientMatches: () -> Unit,
    onSend: (String, Place, Place) -> Unit,
    onSendToSky: (Place) -> Unit,
    onDone: () -> Unit,
    sendingToSky: Boolean = false,
    skyMessage: String? = null,
    initialRecipient: String = "",
    /** How long the enclosed voice memo runs, if one goes with the letter. */
    enclosedVoiceMillis: Long? = null
) {
    var recipientHandle by rememberSaveable { mutableStateOf(initialRecipient) }
    var originId by rememberSaveable { mutableStateOf(letterPlaces.first().id) }
    var destinationId by rememberSaveable { mutableStateOf(letterPlaces[1].id) }
    var pressingWax by rememberSaveable { mutableStateOf(false) }
    val origin = letterPlaces.first { it.id == originId }
    val destination = letterPlaces.first { it.id == destinationId }
    val colors = PidginTheme.colors

    LaunchedEffect(state.sentLetterId) {
        if (state.sentLetterId != null) onDone()
    }
    // A failure lifts the wax again so the error can be read and retried.
    LaunchedEffect(state.message) {
        if (state.message != null) pressingWax = false
    }

    if (pressingWax) {
        WaxPressing(
            senderName = senderName,
            onPressed = { onSend(recipientHandle, origin, destination) }
        )
        return
    }

    PaperScreen {
        TextAction("Back to the letter", onClick = onBack)
        Text(
            "Seal and send",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RecipientLine(
                recipientHandle = recipientHandle,
                onRecipientChange = {
                    recipientHandle = it
                    onSearchRecipients(it)
                },
                friends = friends,
                onRefreshFriends = onRefreshFriends,
                onPick = {
                    recipientHandle = it
                    onClearRecipientMatches()
                }
            )
            RecipientMatches(
                matches = state.recipientMatches,
                typed = recipientHandle,
                onSelect = {
                    recipientHandle = it.handle
                    onClearRecipientMatches()
                }
            )
            LabelledLine("From", senderName)
            enclosedVoiceMillis?.let {
                LabelledLine("Enclosed", "A voice memo, ${VoiceFormats.clock(it)}")
            }
            PlaceLine("Flies from", origin, onSelect = { originId = it.id })
            PlaceLine("Flies to", destination, onSelect = { destinationId = it.id })
            Spacer(Modifier.height(4.dp))
            Text(
                "When should it land?",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
            // Pigeon speed is the default, and it's explained in one line.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.ink)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "Pigeon speed",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.ink
                )
                Text(
                    "${origin.name} to ${destination.name}, " +
                        LetterTimeFormats.flight(pigeonFlightTime(origin, destination)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink2
                )
            }
            Text(
                "Sealed letters can't be edited once the pigeon has flown.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink2
            )
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            skyMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaxSeal(senderName, size = 44.dp)
            PidginButton(
                text = if (state.sending) "Sealing..." else "Seal with wax",
                style = PidginButtonStyle.Seal,
                onClick = { pressingWax = true },
                enabled = !state.sending && recipientHandle.isNotBlank(),
                modifier = Modifier.weight(1f)
            )
        }
        TextAction(
            if (sendingToSky) "Sending it to the sky..." else "Or send it to the sky from here.",
            onClick = { if (!sendingToSky) onSendToSky(origin) },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** The wax pressing down: the seal lands, then the pigeon takes the letter. */
@Composable
private fun WaxPressing(senderName: String, onPressed: () -> Unit) {
    val press = remember { Animatable(2.6f) }
    LaunchedEffect(Unit) {
        press.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
        onPressed()
    }
    PaperScreen(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            WaxSeal(
                senderName,
                size = 120.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = press.value
                    scaleY = press.value
                    alpha = ((2.8f - press.value) / 1.8f).coerceIn(0f, 1f)
                }
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "Sealing your letter...",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RecipientLine(
    recipientHandle: String,
    onRecipientChange: (String) -> Unit,
    friends: FriendUiState,
    onRefreshFriends: () -> Unit,
    onPick: (String) -> Unit
) {
    val colors = PidginTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("To @", style = MaterialTheme.typography.bodyLarge, color = colors.ink2)
            BasicTextField(
                value = recipientHandle,
                onValueChange = onRecipientChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.ink),
                singleLine = true,
                modifier = Modifier.weight(1f)
            ) { inner ->
                Box {
                    if (recipientHandle.isEmpty()) {
                        Text(
                            "a username",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.ink2.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            }
            FriendPickerAction(friends, onSelect = onPick)
        }
        Rule()
        if (friends.message != null) {
            TextAction(
                if (friends.loading) "Fetching your friends..." else "Retry fetching friends",
                onClick = { if (!friends.loading) onRefreshFriends() }
            )
        }
    }
}

@Composable
private fun LabelledLine(label: String, value: String) {
    val colors = PidginTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.ink2)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
        }
        Rule()
    }
}

@Composable
private fun PlaceLine(label: String, selected: Place, onSelect: (Place) -> Unit) {
    val colors = PidginTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { expanded = true },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.ink2)
                Text(
                    "${selected.name}, ${selected.country}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text("Change", style = MaterialTheme.typography.labelMedium, color = colors.ink2)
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
        Rule()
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
private fun FriendPickerAction(state: FriendUiState, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextAction(
            when {
                state.loading -> "Fetching..."
                state.friends.isEmpty() -> "No friends yet"
                else -> "Friends"
            },
            onClick = { if (state.friends.isNotEmpty() && !state.loading) expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.friends.forEach { friend ->
                DropdownMenuItem(
                    text = { Text("${friend.displayName} (@${friend.handle})") },
                    onClick = {
                        onSelect(friend.handle)
                        expanded = false
                    }
                )
            }
        }
    }
}
