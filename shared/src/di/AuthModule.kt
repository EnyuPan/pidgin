package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.data.auth.SupabaseAuthRepository
import ca.uwaterloo.cs346.pidgin.data.auth.authHttpClient
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUseCases
import ca.uwaterloo.cs346.pidgin.ui.auth.AuthViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.dsl.onClose

val authModule = module {
    single { authHttpClient() } onClose { it?.close() }
    // One auth repository serves both the domain interface and the data-layer session.
    single { SupabaseAuthRepository(get()) }
    single<AuthRepository> { get<SupabaseAuthRepository>() }
    single<SupabaseSession> { get<SupabaseAuthRepository>() }
    factory { AuthUseCases(get()) }
    viewModel { AuthViewModel(get()) }
}
