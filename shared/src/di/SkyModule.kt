package ca.uwaterloo.cs346.pidgin.di

import ca.uwaterloo.cs346.pidgin.data.location.DeviceLocationSource
import ca.uwaterloo.cs346.pidgin.data.sky.EsriTileRepository
import ca.uwaterloo.cs346.pidgin.data.sky.SupabaseSkyRepository
import ca.uwaterloo.cs346.pidgin.data.sky.tileHttpClient
import ca.uwaterloo.cs346.pidgin.domain.sky.LocationSource
import ca.uwaterloo.cs346.pidgin.domain.sky.MapTileRepository
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyRepository
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyUseCases
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyViewModel
import io.ktor.client.HttpClient
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose

private val TILES = named("tiles")

// Uses the HttpClient and SupabaseSession from authModule, the LetterClock from letterModule
// and the VoiceMemoRepository from voiceModule.
val skyModule = module {
    single<HttpClient>(TILES) { tileHttpClient() } onClose { it?.close() }
    single<SkyRepository> { SupabaseSkyRepository(get(), get()) }
    single<MapTileRepository> { EsriTileRepository(get(TILES)) }
    single<LocationSource> { DeviceLocationSource() }
    factory { SkyUseCases(get(), get(), get(), get(), get(), get()) }
    viewModel { SkyViewModel(get()) }
}
