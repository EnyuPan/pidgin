package ca.uwaterloo.cs346.pidgin.di

import androidx.room3.Room
import ca.uwaterloo.cs346.pidgin.data.local.DATABASE_NAME
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabase
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabaseConstructor
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import org.koin.core.module.Module
import org.koin.dsl.module

/** On desktop the database lives in a ".pidgin" folder in the user's home directory. */
actual val platformModule: Module = module {
    single {
        val folder = File(System.getProperty("user.home"), ".pidgin").apply { mkdirs() }
        Room.databaseBuilder<PidginDatabase>(File(folder, DATABASE_NAME).absolutePath) {
            PidginDatabaseConstructor.initialize()
        }
    }
    single<HttpClientEngine> { OkHttp.create() }
}
