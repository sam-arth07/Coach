package com.example.coach.feature.booking

import com.example.coach.core.network.ApiException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
class MoveSessionViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val later = FUTURE_MS + HOUR_MS
    private val bookings = FakeBookings(booking("b1")).apply { freeTimes -= FUTURE_MS }
    private val viewModel by lazy { MoveSessionViewModel(bookings) }
    private val effects = mutableListOf<MoveSessionContract.Effect>()

    private fun TestScope.send(vararg intents: MoveSessionContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(MoveSessionContract.Intent.Load("b1"))
    }

    private fun lastMessage() = effects.filterIsInstance<MoveSessionContract.Effect.ShowSnackbar>().last()

    @Test
    fun movesToThePickedTimeAndLeaves() = runTest {
        open()
        assertFalse(viewModel.state.value.canMove)

        send(MoveSessionContract.Intent.OnTimeSelected(later), MoveSessionContract.Intent.OnMoveClicked)

        assertEquals(later, bookings.all.value.single().startsAtEpochMs)
        assertEquals(CoachSnackbarType.Success, lastMessage().type)
        assertEquals(MoveSessionContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun sessionWeeksAheadStartsOnTheDayNearestToIt() = runTest {
        val day = 24 * HOUR_MS
        bookings.freeTimes = listOf(FUTURE_MS - 20 * day, FUTURE_MS + day, FUTURE_MS + 5 * day)
        open()

        assertEquals(listOf(FUTURE_MS + day), viewModel.state.value.times.timesOnSelectedDay)
    }

    @Test
    fun takenTimeLeadsToTheOthers() = runTest {
        open()
        bookings.failure = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        bookings.freeTimes -= later
        send(MoveSessionContract.Intent.OnTimeSelected(later), MoveSessionContract.Intent.OnMoveClicked)

        val state = viewModel.state.value
        assertEquals(later, state.times.takenTime)
        assertNull(state.times.selectedTime)
        assertEquals(listOf(FUTURE_MS + 48 * HOUR_MS), state.times.timesOnSelectedDay)
        assertFalse(state.isMoving)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun sessionThatWasCancelledMeanwhileClosesTheScreen() = runTest {
        open()
        bookings.failure = ApiException("changed", code = "SESSION_CHANGED", httpStatus = 409)
        send(MoveSessionContract.Intent.OnTimeSelected(later), MoveSessionContract.Intent.OnMoveClicked)

        assertEquals(CoachSnackbarType.Error, lastMessage().type)
        assertEquals(MoveSessionContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun otherFailuresKeepThePickedTimeForAnotherTry() = runTest {
        open()
        bookings.failure = IllegalStateException("offline")
        send(MoveSessionContract.Intent.OnTimeSelected(later), MoveSessionContract.Intent.OnMoveClicked)

        assertEquals("offline", lastMessage().message)
        assertEquals(1, effects.size)
        assertTrue(viewModel.state.value.canMove)
    }

    @Test
    fun failedLoadCanBeRetried() = runTest {
        bookings.failure = IllegalStateException("offline")
        open()
        assertEquals("offline", viewModel.state.value.error)

        bookings.failure = null
        send(MoveSessionContract.Intent.OnRetryClicked)
        assertNull(viewModel.state.value.error)
        assertEquals("b1", viewModel.state.value.booking?.id)
    }
}
