package ca.uwaterloo.cs346.pidgin.fakes

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.DraftRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.PlaceRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.TemplateRepository
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone

/*
 * In-memory stand-ins for the data layer. Use cases and ViewModels only depend on the
 * domain interfaces, so tests can swap these in without Room or a network.
 */

object TestData {
    val zone: TimeZone = TimeZone.of("America/Toronto")

    /** Friday 11 September 2026, 9:00 in Waterloo. */
    val now: Instant = Instant.parse("2026-09-11T13:00:00Z")

    fun clock(at: Instant = now): AppClock = AppClock.fixed(at, zone)

    val waterloo = Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204)
    val seoul = Place("seoul", "Seoul", "South Korea", 37.5665, 126.9780)
    val halifax = Place("halifax", "Halifax", "Canada", 44.6488, -63.5752)
    val lisbon = Place("lisbon", "Lisbon", "Portugal", 38.7223, -9.1393)

    val profile = Profile(displayName = "Lacia Moreau", handle = "lacia", home = waterloo)

    fun letter(
        id: String = "letter-1",
        direction: LetterDirection = LetterDirection.SENT,
        correspondent: String = "Min-ji",
        handle: String? = null,
        origin: Place = waterloo,
        destination: Place = seoul,
        sentAt: Instant = now.minus(1.days),
        arrivesAt: Instant = now.plus(3.days),
        openedAt: Instant? = null,
        toSelf: Boolean = false
    ) = Letter(
        id = id,
        direction = direction,
        correspondentName = correspondent,
        correspondentHandle = handle,
        origin = origin,
        destination = destination,
        body = "Dear $correspondent,",
        writtenAt = sentAt,
        sentAt = sentAt,
        arrivesAt = arrivesAt,
        distanceKm = 10_500.0,
        openedAt = openedAt,
        toSelf = toSelf
    )
}

class FakeLetterRepository(initial: List<Letter> = emptyList()) : LetterRepository {
    val letters = MutableStateFlow(initial)
    val sent = mutableListOf<Pair<Letter, Profile>>()
    var syncCalls = 0
    var syncError: Exception? = null

    override fun observeLetters(): Flow<List<Letter>> = letters

    override fun observeLetter(id: String): Flow<Letter?> = letters.map { list ->
        list.find {
            it.id ==
                id
        }
    }

    override suspend fun send(letter: Letter, sender: Profile) {
        sent += letter to sender
        letters.update { it + letter }
    }

    override suspend fun markOpened(id: String, openedAt: Instant) {
        letters.update { list ->
            list.map {
                if (it.id ==
                    id
                ) {
                    it.copy(openedAt = openedAt)
                } else {
                    it
                }
            }
        }
    }

    override suspend fun sync(profile: Profile, now: Instant) {
        syncCalls++
        syncError?.let { throw it }
    }
}

class FakeDraftRepository : DraftRepository {
    val drafts = mutableMapOf<String, Draft>()
    var saveCount = 0

    override suspend fun get(id: String): Draft? = drafts[id]

    override suspend fun save(draft: Draft) {
        saveCount++
        drafts[draft.id] = draft
    }

    override suspend fun delete(id: String) {
        drafts.remove(id)
    }
}

class FakeProfileRepository(initial: Profile? = TestData.profile) : ProfileRepository {
    val profile = MutableStateFlow(initial)

    override fun observeProfile(): Flow<Profile?> = profile

    override suspend fun save(profile: Profile) {
        this.profile.value = profile
    }
}

class FakePlaceRepository : PlaceRepository {
    override suspend fun places(): List<Place> =
        listOf(TestData.halifax, TestData.lisbon, TestData.seoul, TestData.waterloo)
}

class FakeTemplateRepository : TemplateRepository {
    override suspend fun templates(): List<LetterTemplate> = listOf(
        LetterTemplate("birthday", "A birthday", "Another year of you, which I count as luck.")
    )
}
