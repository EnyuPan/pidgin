package ca.uwaterloo.cs346.pidgin.ui.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun LetterArrivedNotificationScreen(letter: Letter, onOpenLetter: () -> Unit, onLater: () -> Unit) {
    PaperScreen(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "A pigeon has landed",
                style = PidginTheme.script.date,
                color = PidginTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            LetterSeal(letter.senderName)
            Spacer(Modifier.height(20.dp))
            Text(
                "From ${letter.senderName}, ${letter.origin.name}.",
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Text(
                "Written ${letter.writtenAt.toLocalDateTime(
                    TimeZone.currentSystemDefault()
                ).date}. " +
                    "Flew ${letter.distanceKm.toInt()} km.",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2,
                textAlign = TextAlign.Center
            )
        }
        PidginButton(
            text = "Break the seal",
            onClick = onOpenLetter,
            modifier = Modifier.fillMaxWidth()
        )
        TextAction(
            "Or leave it for later. It will wait.",
            onClick = onLater
        )
    }
}

@Composable
fun FriendRequestNotificationScreen(
    request: FriendRequest,
    onViewRequest: () -> Unit,
    onLater: () -> Unit
) {
    PaperScreen(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "A friend request has arrived",
                style = PidginTheme.script.date,
                color = PidginTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            LetterSeal(request.otherProfile.displayName)
            Spacer(Modifier.height(20.dp))
            Text(
                "${request.otherProfile.displayName} (@${request.otherProfile.handle})",
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Text(
                "would like to join your dovecote.",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2,
                textAlign = TextAlign.Center
            )
        }
        PidginButton(
            text = "View friend request",
            onClick = onViewRequest,
            modifier = Modifier.fillMaxWidth()
        )
        TextAction(
            "Or leave it for later.",
            onClick = onLater
        )
    }
}

@Composable
private fun LetterSeal(name: String) {
    Box(
        modifier = Modifier
            .size(112.dp)
            .background(PidginTheme.colors.paper2, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(PidginTheme.colors.seal, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.firstOrNull()?.uppercase() ?: "P",
                style = PidginTheme.script.date,
                color = PidginTheme.colors.onSeal
            )
        }
    }
}
