package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.profile.SupabaseProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

// Uses the HttpClient and SupabaseSession provided by authModule.
val profileModule = module {
    single<ProfileRepository> { SupabaseProfileRepository(get(), get()) }
    factory { ProfileUseCases(get(), get(), get()) }
    viewModel { ProfileViewModel(get()) }
}
