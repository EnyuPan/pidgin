package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.sky.SupabaseSkyRepository
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyRepository
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyUseCases
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

// Uses the HttpClient and SupabaseSession from authModule and the LetterClock from letterModule.
val skyModule = module {
    single<SkyRepository> { SupabaseSkyRepository(get(), get()) }
    factory { SkyUseCases(get(), get(), get()) }
    viewModel { SkyViewModel(get()) }
}
