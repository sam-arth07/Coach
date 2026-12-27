package com.example.coach.feature.booking

import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.network.ApiException
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.timeLabel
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SuggestTimeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeChat : QueriesRepository by MockQueriesRepository() {
        val suggested = mutableListOf<Long>()
        val requestIds = mutableListOf<String>()
        var failure: Exception? = null

        override suspend fun suggestTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage {
            requestIds += requestId
            failure?.let { throw it }
            suggested += startsAtEpochMs
            return QueryMessage("m1", threadId, true, "How about this time?", 0, suggestedStartsAtEpochMs = startsAtEpochMs)
        }
    }

    private val later = FUTURE_MS + HOUR_MS
    private val bookings = FakeBookings()
    private val chat = FakeChat()
    private val viewModel by lazy { SuggestTimeViewModel(bookings, chat) }
    private val effects = mutableListOf<SuggestTimeContract.Effect>()

    private fun TestScope.send(vararg intents: SuggestTimeContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(SuggestTimeContract.Intent.Load("t1", "c1"))
    }

    @Test
    fun sendsThePickedTimeAndReturnsToTheChat() = runTest {
        open()
        assertFalse(viewModel.state.value.canSend)

        send(SuggestTimeContract.Intent.OnTimeSelected(later), SuggestTimeContract.Intent.OnSendClicked)

        assertEquals(listOf(later), chat.suggested)
        assertEquals(listOf<SuggestTimeContract.Effect>(SuggestTimeContract.Effect.Sent), effects)
    }

    @Test
    fun aTimeThatWasJustTakenLeadsToTheOthers() = runTest {
        open()
        chat.failure = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        bookings.freeTimes -= later
        send(SuggestTimeContract.Intent.OnTimeSelected(later), SuggestTimeContract.Intent.OnSendClicked)

        val state = viewModel.state.value
        assertEquals(later, state.times.takenTime)
        assertNull(state.times.selectedTime)
        assertFalse(state.isSending)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun aRetryIsTheSameRequest() = runTest {
        open()
        chat.failure = ApiException("offline")
        send(SuggestTimeContract.Intent.OnTimeSelected(later), SuggestTimeContract.Intent.OnSendClicked)
        assertEquals(CoachSnackbarType.Error, (effects.single() as SuggestTimeContract.Effect.ShowSnackbar).type)

        chat.failure = null
        send(SuggestTimeContract.Intent.OnSendClicked)
        assertEquals(1, chat.requestIds.distinct().size)
        assertEquals(listOf(later), chat.suggested)
    }

    @Test
    fun aTimeOutsideTheHoursCanBePickedToo() = runTest {
        open()
        send(SuggestTimeContract.Intent.OnTimeSelected(later), SuggestTimeContract.Intent.OnOtherTimesClicked)
        val outside = viewModel.state.value
        assertTrue(outside.isOutsideHours)
        assertNull(outside.times.selectedTime)
        assertTrue(outside.times.days.size in 13..14)

        val time = outside.times.freeTimes.last()
        send(SuggestTimeContract.Intent.OnTimeSelected(time), SuggestTimeContract.Intent.OnSendClicked)
        assertEquals(listOf(time), chat.suggested)
    }

    @Test
    fun aFreeTimeIsNotOfferedAsOneOutsideTheHours() = runTest {
        open()
        send(SuggestTimeContract.Intent.OnOtherTimesClicked)
        val time = viewModel.state.value.times.freeTimes.last()
        send(SuggestTimeContract.Intent.OnOtherTimesClicked)

        bookings.freeTimes = listOf(time)
        send(SuggestTimeContract.Intent.OnOtherTimesClicked)
        val outside = viewModel.state.value.times.freeTimes
        assertTrue(outside.isNotEmpty())
        assertFalse(time in outside)
    }

    @Test
    fun aRefusedTimeOutsideTheHoursIsNotOfferedAgain() = runTest {
        open()
        send(SuggestTimeContract.Intent.OnOtherTimesClicked)
        val time = viewModel.state.value.times.freeTimes.last()
        chat.failure = ApiException("closed", code = "SLOT_TAKEN", httpStatus = 409)
        send(SuggestTimeContract.Intent.OnTimeSelected(time), SuggestTimeContract.Intent.OnSendClicked)
        assertEquals(time, viewModel.state.value.times.takenTime)
        assertFalse(time in viewModel.state.value.times.freeTimes)

        send(SuggestTimeContract.Intent.OnOtherTimesClicked)
        assertEquals(bookings.freeTimes, viewModel.state.value.times.freeTimes)
    }

    @Test
    fun timesOutsideTheHoursLeaveOutSessionsAndDaysOff() {
        // Midnight on 2100-01-01.
        val utc = TimeZone.UTC
        val session = booking("b1", FUTURE_MS + 10 * HOUR_MS)
        val times = timesToSuggest(FUTURE_MS + 6 * HOUR_MS, utc, utc, 60, listOf(LocalDate(2100, 1, 2)), listOf(session))
        val days = times.map { it.dateIn(utc) }.distinct()
        assertEquals(LocalDate(2100, 1, 1), days.first())
        assertEquals(LocalDate(2100, 1, 14), days.last())
        assertEquals(13, days.size)
        val firstDay = times.filter { it.dateIn(utc) == days.first() }.map { it.timeLabel(utc) }
        assertEquals(listOf("7:30 AM", "8:00 AM", "8:30 AM", "9:00 AM", "11:00 AM"), firstDay.take(5))
        assertEquals("10:00 PM", firstDay.last())
    }

    @Test
    fun changedHoursShowOnTheWayBack() = runTest {
        bookings.freeTimes = emptyList()
        open()
        send(SuggestTimeContract.Intent.OnHoursClicked)
        assertEquals(SuggestTimeContract.Effect.NavigateToHours, effects.single())

        bookings.freeTimes = listOf(later)
        send(SuggestTimeContract.Intent.Load("t1", "c1"))
        assertEquals(listOf(later), viewModel.state.value.times.freeTimes)
    }
}
