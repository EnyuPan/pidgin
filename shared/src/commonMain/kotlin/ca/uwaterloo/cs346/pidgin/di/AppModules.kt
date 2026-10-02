package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.BuildConfig
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabase
import ca.uwaterloo.cs346.pidgin.data.local.buildDatabase
import ca.uwaterloo.cs346.pidgin.data.remote.HttpClientFactory
import ca.uwaterloo.cs346.pidgin.data.remote.LetterRemoteDataSource
import ca.uwaterloo.cs346.pidgin.data.remote.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.repository.DraftRepositoryImpl
import ca.uwaterloo.cs346.pidgin.data.repository.LetterRepositoryImpl
import ca.uwaterloo.cs346.pidgin.data.repository.PlaceRepositoryImpl
import ca.uwaterloo.cs346.pidgin.data.repository.ProfileRepositoryImpl
import ca.uwaterloo.cs346.pidgin.data.repository.TemplateRepositoryImpl
import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.repository.DraftRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.PlaceRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.TemplateRepository
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetPlacesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetTemplatesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveDeskUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveDovecoteUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveSkyUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.OpenLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.PlanFlightUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SealLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.StartDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SyncMailUseCase
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.AppViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DeskViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DovecoteViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.LandedViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ProfileSetupViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ReadingViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SealViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SkyViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.TemplatesViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.WriteViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.bind
import org.koin.dsl.module

/*
 * Koin modules, one per layer. Each line says "when something asks for X, build it like
 * this". Constructors list what a class needs; Koin fills those in with get().
 *
 * - single: one shared instance for the whole app (database, HTTP client, repositories).
 * - factory: a new instance every time (use cases are cheap and hold no state).
 * - viewModel: tied to a screen's lifecycle, survives rotation.
 */

/** Data layer: the only module that knows about Room, Ktor and Supabase. */
val dataModule = module {
    // The platform module supplies a builder that knows where the file lives.
    single { buildDatabase(get()) }
    single { get<PidginDatabase>().letterDao() }
    single { get<PidginDatabase>().draftDao() }
    single { get<PidginDatabase>().profileDao() }

    single {
        SupabaseConfig(url = BuildConfig.SUPABASE_URL, anonKey = BuildConfig.SUPABASE_ANON_KEY)
    }
    single { HttpClientFactory.create(engine = get()) }
    singleOf(::LetterRemoteDataSource)

    // Bind each implementation to its domain interface, so use cases only see the interface.
    singleOf(::LetterRepositoryImpl) bind LetterRepository::class
    singleOf(::DraftRepositoryImpl) bind DraftRepository::class
    singleOf(::ProfileRepositoryImpl) bind ProfileRepository::class
    singleOf(::PlaceRepositoryImpl) bind PlaceRepository::class
    singleOf(::TemplateRepositoryImpl) bind TemplateRepository::class
}

/** Domain layer: use cases, plus the clock they read the time from. */
val domainModule = module {
    single { AppClock() }

    factoryOf(::PlanFlightUseCase)
    factoryOf(::ObserveDeskUseCase)
    factoryOf(::ObserveSkyUseCase)
    factoryOf(::ObserveDovecoteUseCase)
    factoryOf(::StartDraftUseCase)
    factoryOf(::GetDraftUseCase)
    factoryOf(::SaveDraftUseCase)
    factoryOf(::SealLetterUseCase)
    factoryOf(::ObserveLetterUseCase)
    factoryOf(::OpenLetterUseCase)
    factoryOf(::SyncMailUseCase)
    factoryOf(::ObserveProfileUseCase)
    factoryOf(::SaveProfileUseCase)
    factoryOf(::GetPlacesUseCase)
    factoryOf(::GetTemplatesUseCase)
}

/** UI layer: ViewModels. Ones that need a navigation argument receive it as a parameter. */
val uiModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::DeskViewModel)
    viewModelOf(::TemplatesViewModel)
    viewModelOf(::SkyViewModel)
    viewModelOf(::DovecoteViewModel)
    viewModelOf(::ProfileSetupViewModel)
    viewModel { (draftId: String) -> WriteViewModel(draftId, get(), get(), get(), get()) }
    viewModel { (draftId: String) -> SealViewModel(draftId, get(), get(), get(), get(), get()) }
    viewModel { (letterId: String) -> LandedViewModel(letterId, get(), get(), get()) }
    viewModel { (letterId: String) -> ReadingViewModel(letterId, get(), get(), get(), get()) }
}

/**
 * A scope that lives as long as the app. Used for work that must finish even after the
 * screen that started it is gone, such as saving the last words of a draft.
 */
val appScopeModule = module {
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
}

val appModules = listOf(appScopeModule, dataModule, domainModule, uiModule)

/** Starts Koin. Each platform calls this once at launch, adding its own setup in [config]. */
fun initKoin(config: KoinAppDeclaration = {}) {
    startKoin {
        config()
        modules(appModules + platformModule)
    }
}
