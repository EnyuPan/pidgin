package ca.uwaterloo.cs346.pidgin.di

import androidx.room3.Room
import ca.uwaterloo.cs346.pidgin.data.local.DATABASE_NAME
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabase
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabaseConstructor
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single {
        val context = androidContext()
        Room.databaseBuilder<PidginDatabase>(
            context,
            context.getDatabasePath(DATABASE_NAME).absolutePath
        ) { PidginDatabaseConstructor.initialize() }
    }
    single<HttpClientEngine> { OkHttp.create() }
}
