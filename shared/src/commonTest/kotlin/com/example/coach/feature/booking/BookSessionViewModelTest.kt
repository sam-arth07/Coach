package com.example.coach.feature.booking

import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.network.ApiException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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
class BookSessionViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private object Coaches : CoachRepository by MockCoachRepository(MockCoachProfileRepository()) {
        override suspend fun getCoachById(id: String) = Coach(
            id = id,
            name = "Asha",
            categoryIds = emptyList(),
            deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 800,
            experienceYears = 1,
            bio = ""
        )
    }

    private val bookings = FakeBookings()
    private val viewModel by lazy { BookSessionViewModel(Coaches, bookings) }
    private val effects = mutableListOf<BookSessionContract.Effect>()

    private fun TestScope.send(vararg intents: BookSessionContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.openReview() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(
            BookSessionContract.Intent.Load("c1"),
            BookSessionContract.Intent.OnTimeSelected(FUTURE_MS),
            BookSessionContract.Intent.OnContinueClicked,
            BookSessionContract.Intent.OnNoteChanged("Beginner")
        )
    }

    @Test
    fun bookingNeedsAPlaceWhenTheCoachOffersBoth() = runTest {
        openReview()
        assertFalse(viewModel.state.value.canBook)
        send(BookSessionContract.Intent.OnBookClicked)
        assertEquals(emptyList(), bookings.requestIds)

        send(
            BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE),
            BookSessionContract.Intent.OnBookClicked
        )
        assertEquals(1, bookings.requestIds.size)
        assertEquals(BookSessionContract.Effect.NavigateToSessions, effects.last())
    }

    @Test
    fun takenTimeGoesBackToTheTimesAndKeepsTheNote() = runTest {
        openReview()
        bookings.failure = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        bookings.freeTimes -= FUTURE_MS
        send(
            BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE),
            BookSessionContract.Intent.OnBookClicked
        )
        val state = viewModel.state.value
        assertFalse(state.isReviewing)
        assertEquals(FUTURE_MS, state.times.takenTime)
        assertNull(state.times.selectedTime)
        assertEquals("Beginner", state.note)
        assertEquals(listOf(FUTURE_MS + HOUR_MS), state.times.timesOnSelectedDay)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun retryAfterALostResponseRepeatsTheRequestId() = runTest {
        openReview()
        bookings.failure = IllegalStateException("response lost")
        send(
            BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE),
            BookSessionContract.Intent.OnBookClicked
        )
        assertIs<BookSessionContract.Effect.ShowSnackbar>(effects.single())
        assertTrue(viewModel.state.value.isReviewing)
        bookings.failure = null
        send(BookSessionContract.Intent.OnBookClicked)
        assertEquals(1, bookings.requestIds.distinct().size)
        assertEquals(2, bookings.requestIds.size)
    }

    @Test
    fun backGoesOneStepAndThenAsksAboutTheNote() = runTest {
        openReview()
        send(BookSessionContract.Intent.OnBackClicked)
        assertFalse(viewModel.state.value.isReviewing)
        assertEquals(FUTURE_MS, viewModel.state.value.times.selectedTime)

        send(BookSessionContract.Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)
        assertEquals(emptyList(), effects)
        send(BookSessionContract.Intent.OnDiscardConfirmed)
        assertEquals<List<BookSessionContract.Effect>>(listOf(BookSessionContract.Effect.NavigateBack), effects)
    }

    @Test
    fun timePickedOnTheCoachsPageLeavesOnlyTheLastStep() = runTest {
        send(BookSessionContract.Intent.Load("c1", FUTURE_MS + HOUR_MS))
        assertTrue(viewModel.state.value.isReviewing)
        assertEquals(FUTURE_MS + HOUR_MS, viewModel.state.value.times.selectedTime)
    }

    @Test
    fun pickedTimeThatIsGoneLeadsToTheOthers() = runTest {
        bookings.freeTimes -= FUTURE_MS
        send(BookSessionContract.Intent.Load("c1", FUTURE_MS))
        assertFalse(viewModel.state.value.isReviewing)
        assertEquals(FUTURE_MS, viewModel.state.value.times.takenTime)
        assertEquals(listOf(FUTURE_MS + HOUR_MS), viewModel.state.value.times.timesOnSelectedDay)
    }

    @Test
    fun anotherDayForgetsTheTime() = runTest {
        openReview()
        assertEquals(2, viewModel.state.value.times.days.size)
        send(BookSessionContract.Intent.OnDaySelected(viewModel.state.value.times.days.last()))
        assertNull(viewModel.state.value.times.selectedTime)
        assertEquals(listOf(FUTURE_MS + 48 * HOUR_MS), viewModel.state.value.times.timesOnSelectedDay)
    }

    @Test
    fun bookingMadeWhileTheFormWasCoveredIsReportedWhenItIsShownAgain() = runTest {
        send(
            BookSessionContract.Intent.Load("c1"),
            BookSessionContract.Intent.OnTimeSelected(FUTURE_MS),
            BookSessionContract.Intent.OnContinueClicked,
            BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE),
            BookSessionContract.Intent.OnBookClicked
        )

        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
        assertEquals(BookSessionContract.Effect.NavigateToSessions, effects.last())
    }
}
