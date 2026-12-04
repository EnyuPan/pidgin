package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.letter.SupabaseLetterRepository
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterUseCases
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterViewModel
import kotlin.time.Clock
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val letterModule = module {
    single<LetterRepository> { SupabaseLetterRepository(get(), get()) }
    single<LetterClock> { LetterClock { Clock.System.now() } }
    factory { LetterUseCases(get(), get(), get(), get()) }
    viewModel { LetterViewModel(get()) }
}
