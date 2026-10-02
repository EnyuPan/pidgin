package ca.uwaterloo.cs346.pidgin.di

import androidx.room3.Room
import ca.uwaterloo.cs346.pidgin.data.local.DATABASE_NAME
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabase
import ca.uwaterloo.cs346.pidgin.data.local.PidginDatabaseConstructor
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** On iOS the database lives in the app's Documents folder. */
actual val platformModule: Module = module {
    single {
        Room.databaseBuilder<PidginDatabase>("${documentsDirectory()}/$DATABASE_NAME") {
            PidginDatabaseConstructor.initialize()
        }
    }
    single<HttpClientEngine> { Darwin.create() }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentsDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    return requireNotNull(url?.path) { "No Documents directory" }
}
