package com.example.coach.feature.booking

import com.example.coach.core.model.OwnTime
import com.example.coach.core.network.ApiException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SessionTimesViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val bookings = FakeBookings()
    private val viewModel by lazy { SessionTimesViewModel(bookings) }
    private val effects = mutableListOf<SessionTimesContract.Effect>()

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        viewModel.handleIntent(SessionTimesContract.Intent.Load)
        runCurrent()
    }

    private fun first(): OwnTime = viewModel.state.value.shownTimes.first()

    private fun TestScope.tapFirst() {
        viewModel.handleIntent(SessionTimesContract.Intent.OnTimeClicked(first()))
        runCurrent()
    }

    @Test
    fun aTapClosesATimeAndAnotherOpensIt() = runTest {
        open()
        assertFalse(first().closed)

        tapFirst()
        assertTrue(first().closed)
        assertEquals(setOf(FUTURE_MS), bookings.closed)

        tapFirst()
        assertFalse(first().closed)
        assertTrue(bookings.closed.isEmpty())
    }

    @Test
    fun aTapShowsBeforeItIsSavedAndTheLastOneCounts() = runTest {
        open()
        val saving = CompletableDeferred<Unit>()
        bookings.closePending = saving

        tapFirst()
        assertTrue(first().closed)
        tapFirst()
        assertFalse(first().closed)

        saving.complete(Unit)
        runCurrent()
        assertFalse(first().closed)
        assertTrue(bookings.closed.isEmpty())
        assertTrue(viewModel.state.value.pending.isEmpty())
    }

    @Test
    fun aTimeThatCannotBeSavedIsOpenAgain() = runTest {
        open()
        bookings.failure = ApiException("offline")
        tapFirst()

        assertFalse(first().closed)
        assertEquals("offline", (effects.single() as SessionTimesContract.Effect.ShowSnackbar).message)
    }

    @Test
    fun aTimeThatWasJustBookedDisappears() = runTest {
        open()
        bookings.failure = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        bookings.freeTimes -= FUTURE_MS
        tapFirst()

        assertEquals(FUTURE_MS + HOUR_MS, first().startsAtEpochMs)
        assertEquals(1, effects.size)
    }
}
