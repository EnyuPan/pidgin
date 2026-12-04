package ca.uwaterloo.cs346.pidgin.ui.voice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceUseCases
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.TextActionEmphasis
import ca.uwaterloo.cs346.pidgin.ui.format.VoiceFormats
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * One voice memo, ready to play: an inked play button, a hairline that fills as it plays,
 * and its length. Used for the writer's own recording and for memos in received letters.
 */
@Composable
fun VoiceMemoLine(
    label: String,
    durationMillis: Long,
    playing: Boolean,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = PidginTheme.colors
    // How far through the memo we are. Playback reports only start and end, so the line
    // runs at the memo's own pace while it plays.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(playing, durationMillis) {
        progress.snapTo(0f)
        if (playing) {
            progress.animateTo(
                1f,
                tween(durationMillis.toInt().coerceAtLeast(1), easing = LinearEasing)
            )
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayButton(playing, onClick = if (playing) onStop else onPlay)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Text(
                    if (playing) {
                        "${VoiceFormats.clock((progress.value * durationMillis).toLong())} / " +
                            VoiceFormats.clock(durationMillis)
                    } else {
                        VoiceFormats.clock(durationMillis)
                    },
                    style = PidginTheme.meta
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.rule)) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.value)
                        .height(1.dp)
                        .background(colors.ink)
                )
            }
        }
        trailing?.invoke()
    }
}

/** A small inked circle with a play triangle, or a stop square while playing. */
@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    val colors = PidginTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .border(1.dp, colors.ink, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (playing) "Stop" else "Play" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(12.dp)) {
            if (playing) {
                drawRect(
                    colors.ink,
                    topLeft = Offset(1f, 1f),
                    size = Size(
                        size.width - 2f,
                        size.height - 2f
                    )
                )
            } else {
                val triangle = Path().apply {
                    moveTo(size.width * 0.15f, 0f)
                    lineTo(size.width, size.height / 2)
                    lineTo(size.width * 0.15f, size.height)
                    close()
                }
                drawPath(triangle, colors.ink)
            }
        }
    }
}

/**
 * The Dictate tool on the Write screen (docs/wire-vellum.png, screen 3). Speak the letter,
 * then choose: have it written out on the paper, tuck the recording in with the letter so
 * they hear your voice, or both.
 */
@Composable
fun DictatePanel(
    state: VoiceUiState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onDictate: () -> Unit,
    onEnclose: () -> Unit,
    onDiscard: () -> Unit,
    onPlayRecorded: () -> Unit,
    onStopPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PidginTheme.colors
    val recorded = state.recorded
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.rule)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.s)
    ) {
        when {
            state.recording -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecordingDot()
                Text(
                    "Listening  ${VoiceFormats.clock(state.recordingMillis)} / " +
                        VoiceFormats.clock(VoiceUseCases.MAX_RECORDING_MILLIS),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
                PidginButton("Stop", onClick = onStopRecording, style = PidginButtonStyle.Outlined)
            }

            recorded != null -> {
                VoiceMemoLine(
                    label = "Your recording",
                    durationMillis = recorded.durationMillis,
                    playing = state.playing == VoiceTrack.Recorded,
                    onPlay = onPlayRecorded,
                    onStop = onStopPlaying
                )
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    TextAction(
                        if (state.dictating) "Writing it out..." else "Write it out",
                        onClick = onDictate,
                        emphasis = TextActionEmphasis.Strong,
                        enabled = !state.dictating
                    )
                    TextAction(
                        "Enclose with the letter",
                        onClick = onEnclose,
                        emphasis = TextActionEmphasis.Strong,
                        enabled = !state.dictating
                    )
                    TextAction(
                        "Discard",
                        onClick = onDiscard,
                        emphasis = TextActionEmphasis.Destructive,
                        enabled = !state.dictating
                    )
                }
            }

            else -> {
                Text(
                    "Speak your letter. Pidgin can write it out for you, or tuck the " +
                        "recording in with the letter so they hear your voice.",
                    style = PidginTheme.meta
                )
                PidginButton(
                    "Start recording",
                    onClick = onStartRecording,
                    style = PidginButtonStyle.Outlined
                )
            }
        }
        state.message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** A wax-red dot that breathes while the microphone is listening. */
@Composable
private fun RecordingDot() {
    val breathing by rememberInfiniteTransition(label = "recording").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "recording dot"
    )
    Box(
        Modifier
            .size(12.dp)
            .alpha(breathing)
            .background(PidginTheme.colors.seal, CircleShape)
    )
}
