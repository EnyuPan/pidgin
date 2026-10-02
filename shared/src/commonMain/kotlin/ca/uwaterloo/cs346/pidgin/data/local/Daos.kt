package ca.uwaterloo.cs346.pidgin.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Room DAOs. Queries that return [Flow] re-emit whenever their table changes, which is
 * how the UI updates on its own after a letter is sealed or opened.
 */
@Dao
interface LetterDao {
    @Query("SELECT * FROM letters ORDER BY arrivesAtMillis")
    fun observeAll(): Flow<List<LetterEntity>>

    @Query("SELECT * FROM letters WHERE id = :id")
    fun observeById(id: String): Flow<LetterEntity?>

    @Upsert
    suspend fun upsert(letter: LetterEntity)

    /** Letters downloaded twice are only stored once. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(letters: List<LetterEntity>)

    @Query("UPDATE letters SET openedAtMillis = :openedAtMillis WHERE id = :id")
    suspend fun markOpened(id: String, openedAtMillis: Long)

    @Query("UPDATE letters SET uploaded = 1 WHERE id = :id")
    suspend fun markUploaded(id: String)

    @Query("SELECT * FROM letters WHERE uploaded = 0")
    suspend fun pendingUploads(): List<LetterEntity>
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts WHERE id = :id")
    suspend fun get(id: String): DraftEntity?

    @Upsert
    suspend fun upsert(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 0")
    fun observe(): Flow<ProfileEntity?>

    @Upsert
    suspend fun upsert(profile: ProfileEntity)
}
