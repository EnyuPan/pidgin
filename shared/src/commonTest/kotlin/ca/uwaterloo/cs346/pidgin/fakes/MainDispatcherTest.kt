package ca.uwaterloo.cs346.pidgin.fakes

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * ViewModels launch coroutines on Dispatchers.Main, which doesn't exist in a plain unit
 * test. Extending this swaps in a test dispatcher whose virtual clock runTest shares, so
 * delays (like the autosave pause) finish instantly when the test advances time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest {
    @BeforeTest
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()
}
