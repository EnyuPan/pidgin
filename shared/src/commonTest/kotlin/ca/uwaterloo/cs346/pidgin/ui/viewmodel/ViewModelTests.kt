package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.GetPlacesUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveDeskUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.ObserveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.PlanFlightUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveDraftUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SaveProfileUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SealLetterUseCase
import ca.uwaterloo.cs346.pidgin.domain.usecase.SyncMailUseCase
import ca.uwaterloo.cs346.pidgin.fakes.FakeDraftRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeLetterRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakePlaceRepository
import ca.uwaterloo.cs346.pidgin.fakes.FakeProfileRepository
import ca.uwaterloo.cs346.pidgin.fakes.MainDispatcherTest
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DeskViewModelTest : MainDispatcherTest() {
    @Test
    fun deskStateIsWordedForDisplay() = runTest {
        val now = TestData.now
        val letters = FakeLetterRepository(
            listOf(
                TestData.letter(
                    id = "out",
                    correspondent = "Min-ji",
                    arrivesAt = now.plus(4.days)
                ),
                TestData.letter(
                    id = "in",
                    direction = LetterDirection.RECEIVED,
                    correspondent = "Daniel",
                    origin = TestData.lisbon,
                    arrivesAt = now.minus(2.hours)
                )
            )
        )
        val profiles = FakeProfileRepository()
        val viewModel = DeskViewModel(
            ObserveDeskUseCase(letters, profiles, TestData.clock()),
            SyncMailUseCase(letters, profiles, TestData.clock()),
            TestData.clock()
        )
        // stateIn(WhileSubscribed) only runs while someone is collecting, like a screen would.
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.loading)
        assertEquals("Friday, the 11th of September", state.dateLine)
        assertEquals("Good morning, Lacia.", state.greeting)
        assertEquals(
            LetterRowUi("out", "To Min-ji, Seoul", "Lands Tuesday, 4 days to go"),
            state.inFlight.single()
        )
        assertEquals(
            LetterRowUi(
                "in",
                "From Daniel, Lisbon",
                "Landed this morning. Unopened.",
                sealInitial = "Daniel"
            ),
            state.received.single()
        )
    }

    @Test
    fun refreshSurvivesBeingOffline() = runTest {
        val letters = FakeLetterRepository().apply { syncError = RuntimeException("offline") }
        val profiles = FakeProfileRepository()
        val viewModel = DeskViewModel(
            ObserveDeskUseCase(letters, profiles, TestData.clock()),
            SyncMailUseCase(letters, profiles, TestData.clock()),
            TestData.clock()
        )

        viewModel.refresh()
        runCurrent()

        assertEquals(1, letters.syncCalls)
        assertFalse(viewModel.uiState.value.refreshing)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WriteViewModelTest : MainDispatcherTest() {
    private val drafts = FakeDraftRepository().apply {
        drafts["d"] = Draft("d", "Dear Min-ji,", TestData.now, TestData.now)
    }

    private fun TestScope.viewModel() = WriteViewModel(
        "d",
        GetDraftUseCase(drafts),
        SaveDraftUseCase(drafts, TestData.clock()),
        TestData.clock(),
        appScope = backgroundScope
    )

    @Test
    fun loadsTheDraftWithItsDateStamp() = runTest {
        val state = viewModel().uiState.value

        assertEquals("Dear Min-ji,", state.body)
        assertEquals("11 September 2026", state.dateStamp)
        assertEquals(2, state.wordCount)
    }

    @Test
    fun autosavesOnceTypingPauses() = runTest {
        val viewModel = viewModel()

        viewModel.onBodyChange("Dear Min-ji, I")
        advanceTimeBy(100)
        viewModel.onBodyChange("Dear Min-ji, I miss")
        advanceTimeBy(100)
        assertEquals(0, drafts.saveCount, "nothing is saved while still typing")

        advanceTimeBy(WriteViewModel.AUTOSAVE_DELAY.inWholeMilliseconds + 1)
        assertEquals(1, drafts.saveCount)
        assertEquals("Dear Min-ji, I miss", drafts.drafts.getValue("d").body)
    }

    @Test
    fun sealingSavesStraightAwayAndThenNavigates() = runTest {
        val viewModel = viewModel()
        viewModel.onBodyChange("Dear Min-ji, see you soon.")

        viewModel.onSealClick()
        val event = viewModel.events.first()

        assertEquals(WriteEvent.GoToSeal("d"), event)
        assertEquals("Dear Min-ji, see you soon.", drafts.drafts.getValue("d").body)
    }

    @Test
    fun aMissingDraftIsReported() = runTest {
        drafts.drafts.clear()

        assertTrue(viewModel().uiState.value.missing)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SealViewModelTest : MainDispatcherTest() {
    private val drafts = FakeDraftRepository().apply {
        drafts["d"] = Draft("d", "Dear Min-ji,", TestData.now, TestData.now)
    }
    private val letters = FakeLetterRepository()
    private val profiles = FakeProfileRepository()
    private val planFlight = PlanFlightUseCase(TestData.clock())

    private fun viewModel() = SealViewModel(
        "d",
        ObserveProfileUseCase(profiles),
        GetPlacesUseCase(FakePlaceRepository()),
        planFlight,
        SealLetterUseCase(drafts, letters, profiles, planFlight),
        TestData.clock()
    )

    @Test
    fun showsHowLongAPigeonWouldTakeOnceACityIsChosen() = runTest {
        val viewModel = viewModel()
        assertEquals("Pick a city to see how long", viewModel.uiState.value.pigeonSpeedLabel)

        viewModel.onRecipientPlaceChange(TestData.seoul)

        assertEquals("Waterloo to Seoul, 6 days", viewModel.uiState.value.pigeonSpeedLabel)
    }

    @Test
    fun canOnlySealOnceTheLetterHasSomewhereToGo() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.canSeal)

        viewModel.onRecipientNameChange("Min-ji Park")
        assertFalse(viewModel.uiState.value.canSeal)
        viewModel.onRecipientPlaceChange(TestData.seoul)
        assertTrue(viewModel.uiState.value.canSeal)

        viewModel.onTimingChange(TimingChoice.OnDate)
        assertFalse(viewModel.uiState.value.canSeal, "a date has to be picked first")
        viewModel.onDateChosen(LocalDate(2026, 12, 25))
        assertTrue(viewModel.uiState.value.canSeal)
    }

    @Test
    fun sealingSendsTheLetter() = runTest {
        val viewModel = viewModel()
        viewModel.onRecipientNameChange("Min-ji Park")
        viewModel.onRecipientPlaceChange(TestData.seoul)
        viewModel.onRecipientHandleChange("@minji")

        viewModel.onSeal()
        viewModel.sealed.first()

        val letter = letters.sent.single().first
        assertEquals("Min-ji Park", letter.correspondentName)
        assertEquals("minji", letter.correspondentHandle)
        assertNull(drafts.drafts["d"])
    }

    @Test
    fun writingToFutureMeDefaultsToAChosenDate() = runTest {
        val viewModel = viewModel()

        viewModel.onSendToSelfChange(true)

        val state = viewModel.uiState.value
        assertEquals(TimingChoice.OnDate, state.timing)
        assertEquals(LocalDate(2026, 9, 12), state.earliestDate)
        assertFalse(state.canSeal)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSetupViewModelTest : MainDispatcherTest() {
    @Test
    fun savesANewProfile() = runTest {
        val profiles = FakeProfileRepository(initial = null)
        val viewModel = ProfileSetupViewModel(
            ObserveProfileUseCase(profiles),
            SaveProfileUseCase(profiles),
            GetPlacesUseCase(FakePlaceRepository())
        )
        assertFalse(viewModel.uiState.value.isEditing)

        viewModel.onDisplayNameChange("Lacia")
        viewModel.onHandleChange("Lacia")
        viewModel.onHomeChange(TestData.waterloo)
        viewModel.onInterestsChange("cities, cooking")
        viewModel.onSave()
        viewModel.saved.first()

        val saved = assertNotNull(profiles.profile.value)
        assertEquals("lacia", saved.handle)
        assertEquals(listOf("cities", "cooking"), saved.interests)
    }

    @Test
    fun showsWhyAPigeonIDWasRejected() = runTest {
        val profiles = FakeProfileRepository(initial = null)
        val viewModel = ProfileSetupViewModel(
            ObserveProfileUseCase(profiles),
            SaveProfileUseCase(profiles),
            GetPlacesUseCase(FakePlaceRepository())
        )
        viewModel.onDisplayNameChange("Lacia")
        viewModel.onHandleChange("no spaces allowed")
        viewModel.onHomeChange(TestData.waterloo)

        viewModel.onSave()

        assertNotNull(viewModel.uiState.value.error)
        assertNull(profiles.profile.value)
    }
}
