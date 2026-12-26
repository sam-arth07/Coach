package com.example.coach.feature.booking

import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.QueryMessage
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
        assertEquals(listOf<SuggestTimeContract.Effect>(SuggestTimeContract.Effect.NavigateBack), effects)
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
