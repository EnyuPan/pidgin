package ca.uwaterloo.cs346.pidgin.data.repository

import ca.uwaterloo.cs346.pidgin.data.local.LetterDao
import ca.uwaterloo.cs346.pidgin.data.local.LetterEntity
import ca.uwaterloo.cs346.pidgin.data.remote.HttpClientFactory
import ca.uwaterloo.cs346.pidgin.data.remote.LetterRemoteDataSource
import ca.uwaterloo.cs346.pidgin.data.remote.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest

/** A LetterDao backed by a list, so the repository can be tested without Room. */
private class InMemoryLetterDao : LetterDao {
    val rows = MutableStateFlow<List<LetterEntity>>(emptyList())

    override fun observeAll(): Flow<List<LetterEntity>> = rows.map { list ->
        list.sortedBy { it.arrivesAtMillis }
    }

    override fun observeById(id: String): Flow<LetterEntity?> = rows.map { list ->
        list.find {
            it.id ==
                id
        }
    }

    override suspend fun upsert(letter: LetterEntity) = rows.update { list ->
        list.filter {
            it.id !=
                letter.id
        } +
            letter
    }

    override suspend fun insertIfAbsent(letters: List<LetterEntity>) =
        rows.update { list -> list + letters.filter { new -> list.none { it.id == new.id } } }

    override suspend fun markOpened(id: String, openedAtMillis: Long) = rows.update { list ->
        list.map {
            if (it.id ==
                id
            ) {
                it.copy(openedAtMillis = openedAtMillis)
            } else {
                it
            }
        }
    }

    override suspend fun markUploaded(id: String) =
        rows.update { list -> list.map { if (it.id == id) it.copy(uploaded = true) else it } }

    override suspend fun pendingUploads(): List<LetterEntity> = rows.value.filter { !it.uploaded }
}

class LetterRepositoryImplTest {
    private val dao = InMemoryLetterDao()
    private val config = SupabaseConfig("https://example.supabase.co", "key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun aLetterThatFailsToUploadIsRetriedOnTheNextSync() = runTest {
        var online = false
        var uploads = 0
        val engine = MockEngine { request ->
            if (!online) error("no network")
            if (request.method == HttpMethod.Post) {
                uploads++
                respond("", HttpStatusCode.Created)
            } else {
                respond("[]", HttpStatusCode.OK, json)
            }
        }
        val repository =
            LetterRepositoryImpl(
                dao,
                LetterRemoteDataSource(HttpClientFactory.create(engine), config)
            )
        val letter = TestData.letter(handle = "minji")

        repository.send(letter, TestData.profile)
        assertFalse(dao.rows.value.single().uploaded, "saved locally even though the upload failed")

        online = true
        repository.sync(TestData.profile, TestData.now)

        assertEquals(1, uploads)
        assertTrue(dao.rows.value.single().uploaded)
    }

    @Test
    fun lettersWithoutAPigeonIDStayOnTheDevice() = runTest {
        val engine = MockEngine { error("should not be called") }
        val repository =
            LetterRepositoryImpl(
                dao,
                LetterRemoteDataSource(HttpClientFactory.create(engine), config)
            )

        repository.send(TestData.letter(handle = null), TestData.profile)

        assertTrue(dao.rows.value.single().uploaded)
    }

    @Test
    fun withoutSupabaseCredentialsEverythingStaysLocal() = runTest {
        val engine = MockEngine { error("should not be called") }
        val remote =
            LetterRemoteDataSource(HttpClientFactory.create(engine), SupabaseConfig("", ""))
        val repository = LetterRepositoryImpl(dao, remote)

        repository.send(TestData.letter(handle = "minji"), TestData.profile)
        repository.sync(TestData.profile, TestData.now)

        assertEquals(1, dao.rows.value.size)
    }
}
