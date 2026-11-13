package ca.uwaterloo.cs346.pidgin.ui.notification

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.ui.components.Envelope
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.ruledPaper
import ca.uwaterloo.cs346.pidgin.ui.format.DeskFormats
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The arrival moment (docs/wire-vellum.png, screen 7): the envelope, the seal, the
 * distance, then one action. Breaking the seal cracks the wax and the letter slides out.
 */
@Composable
fun LetterArrivedNotificationScreen(letter: Letter, onOpenLetter: () -> Unit, onLater: () -> Unit) {
    var breaking by remember { mutableStateOf(false) }
    val opening = remember { Animatable(0f) }
    LaunchedEffect(breaking) {
        if (breaking) {
            opening.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
            onOpenLetter()
        }
    }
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
            Spacer(Modifier.height(24.dp))
            OpeningEnvelope(letter.senderName, progress = opening.value)
            Spacer(Modifier.height(24.dp))
            Text(
                "From ${letter.senderName}, ${letter.origin.name}.",
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Text(
                "Written ${DeskFormats.stampDate(
                    letter.writtenAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
                )}. Flew ${letter.distanceKm.toInt()} km.",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2,
                textAlign = TextAlign.Center
            )
        }
        PidginButton(
            text = if (breaking) "Breaking the seal..." else "Break the seal",
            style = PidginButtonStyle.Seal,
            onClick = { breaking = true },
            enabled = !breaking,
            modifier = Modifier.fillMaxWidth()
        )
        TextAction(
            "Or leave it for later. It will wait.",
            onClick = { if (!breaking) onLater() }
        )
    }
}

/** The envelope with its letter easing out as [progress] runs from 0 to 1. */
@Composable
private fun OpeningEnvelope(sealName: String, progress: Float) {
    val colors = PidginTheme.colors
    Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.height(210.dp)) {
        // The letter, rising from inside the envelope.
        Column(
            modifier = Modifier
                .offset(y = (-54).dp * progress)
                .size(width = 200.dp, height = 120.dp)
                .background(colors.paper)
                .border(1.dp, colors.rule)
                .padding(12.dp)
                .ruledPaper(lineHeight = 18.sp)
        ) {}
        Envelope(
            sealName,
            modifier = Modifier.size(width = 250.dp, height = 150.dp),
            sealScale = 1f + progress * 0.8f,
            sealAlpha = 1f - progress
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
