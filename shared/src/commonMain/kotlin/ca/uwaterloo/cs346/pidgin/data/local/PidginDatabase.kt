package ca.uwaterloo.cs346.pidgin.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * The local SQLite database. Bump [version] and add a migration whenever an entity
 * changes; Room records each version's schema in shared/schemas.
 */
@Database(
    entities = [LetterEntity::class, DraftEntity::class, ProfileEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(PidginDatabaseConstructor::class)
abstract class PidginDatabase : RoomDatabase() {
    abstract fun letterDao(): LetterDao

    abstract fun draftDao(): DraftDao

    abstract fun profileDao(): ProfileDao
}

/** Room generates the real implementation of this for each platform. */
@Suppress("KotlinNoActualForExpect")
expect object PidginDatabaseConstructor : RoomDatabaseConstructor<PidginDatabase> {
    override fun initialize(): PidginDatabase
}

/**
 * Finishes a platform's database builder. Each platform only decides where the file
 * lives (see PlatformModule.kt); everything else is the same everywhere.
 */
fun buildDatabase(builder: RoomDatabase.Builder<PidginDatabase>): PidginDatabase = builder
    // SQLite compiled into the app, so it behaves the same on Android, iOS and desktop.
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()

const val DATABASE_NAME = "pidgin.db"
