package ca.uwaterloo.cs346.pidgin.data.voice

import ca.uwaterloo.cs346.pidgin.domain.voice.VoicePlayer
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceRecorder

/*
 * The microphone and speaker differ on each platform, so each one supplies its own
 * (src@android/data/voice and src@jvm/data/voice). The rest of the app only sees the
 * domain's VoiceRecorder and VoicePlayer.
 */

/** Records at most [maxMillis] of audio; anything said after that is not kept. */
expect fun platformVoiceRecorder(maxMillis: Long): VoiceRecorder

expect fun platformVoicePlayer(): VoicePlayer
