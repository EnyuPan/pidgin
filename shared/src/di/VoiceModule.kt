package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.voice.KoogDictation
import ca.uwaterloo.cs346.pidgin.data.voice.SupabaseVoiceMemoRepository
import ca.uwaterloo.cs346.pidgin.data.voice.platformVoicePlayer
import ca.uwaterloo.cs346.pidgin.data.voice.platformVoiceRecorder
import ca.uwaterloo.cs346.pidgin.domain.voice.Dictation
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import ca.uwaterloo.cs346.pidgin.domain.voice.VoicePlayer
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceRecorder
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceUseCases
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val voiceModule = module {
    single<VoiceRecorder> { platformVoiceRecorder(VoiceUseCases.MAX_RECORDING_MILLIS) }
    single<VoicePlayer> { platformVoicePlayer() }
    single<VoiceMemoRepository> { SupabaseVoiceMemoRepository(get(), get()) }
    single<Dictation> { KoogDictation() }
    factory { VoiceUseCases(get(), get(), get(), get()) }
    viewModel { VoiceViewModel(get()) }
}
