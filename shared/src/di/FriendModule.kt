package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.friend.SupabaseFriendRepository
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRepository
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendUseCases
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val friendModule = module {
    single<FriendRepository> { SupabaseFriendRepository(get(), get()) }
    factory { FriendUseCases(get(), get()) }
    viewModel { FriendViewModel(get()) }
}
