package com.example.coach.feature.booking

import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryThread
import com.example.coach.core.network.ApiException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private const val WEEK_MS = 7 * 24 * HOUR_MS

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

    private val inbox = MutableStateFlow<Inbox>(Inbox.Loaded(emptyList<QueryThread>()))
    private val chats = object : QueriesRepository by MockQueriesRepository() {
        override fun inbox(asCoach: Boolean) = inbox
    }
    private val bookings = FakeBookings()
    private val viewModel by lazy { BookSessionViewModel(Coaches, bookings, chats) }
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
    fun whomNoTimeSuitsAsksForAnotherOne() = runTest {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(BookSessionContract.Intent.Load("c1"), BookSessionContract.Intent.OnAskForTimeClicked)
        val draft = "Hi Asha! I'd like to book a session, but none of your free times work for me. Could we find another time?"
        assertEquals(BookSessionContract.Effect.NavigateToMessage("c1", threadId = null, draft), effects.last())

        // In the chat, once there is one.
        inbox.value = Inbox.Loaded(listOf(QueryThread("t1", "c1", "Asha", "Ravi", "", 0)))
        runCurrent()
        send(BookSessionContract.Intent.OnAskForTimeClicked)
        assertEquals(BookSessionContract.Effect.NavigateToMessage("c1", "t1", draft), effects.last())
    }

    @Test
    fun aTimeSuggestedOnlyToThemCanBeBooked() = runTest {
        val outsideHours = FUTURE_MS + HOUR_MS / 2
        bookings.suggestedTimes = listOf(outsideHours, FUTURE_MS)
        send(BookSessionContract.Intent.Load("c1", outsideHours))
        assertTrue(viewModel.state.value.isReviewing)
        assertEquals(outsideHours, viewModel.state.value.times.selectedTime)
        assertEquals((bookings.freeTimes + outsideHours).sorted(), viewModel.state.value.times.freeTimes)
    }

    @Test
    fun aCoachOnABreakIsOnlyAskedByPeopleTheyKnow() = runTest {
        val paused = Coaches.getCoachById("c1").copy(acceptingRequests = false)
        assertFalse(BookSessionContract.State(paused).canAskForTime)
        assertTrue(BookSessionContract.State(paused, threadId = "t1").canAskForTime)
    }

    @Test
    fun withNothingFreeTheLearnerCanAskToBeTold() = runTest {
        bookings.freeTimes = emptyList()
        send(BookSessionContract.Intent.Load("c1"))
        assertFalse(viewModel.state.value.isAlertOn)

        send(BookSessionContract.Intent.OnAlertClicked)
        assertTrue(viewModel.state.value.isAlertOn)
        assertEquals(setOf("c1"), bookings.alerts.toSet())

        bookings.failure = Exception("offline")
        send(BookSessionContract.Intent.OnAlertClicked)
        assertTrue(viewModel.state.value.isAlertOn)
        assertFalse(viewModel.state.value.isSavingAlert)

        // The notification came, and the learner is back on this screen.
        bookings.failure = null
        bookings.freeTimes = listOf(FUTURE_MS)
        send(BookSessionContract.Intent.Load("c1"))
        assertEquals(listOf(FUTURE_MS), viewModel.state.value.times.freeTimes)
        assertFalse(viewModel.state.value.canAskForAlert)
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
        assertEquals(FUTURE_MS, viewModel.state.value.booked?.startsAtEpochMs)
        assertEquals(emptyList(), effects)

        // From here on nothing is booked twice, and back doesn't return to the form.
        send(BookSessionContract.Intent.OnBookClicked, BookSessionContract.Intent.OnBackClicked)
        assertEquals(1, bookings.requestIds.size)
        assertEquals<List<BookSessionContract.Effect>>(listOf(BookSessionContract.Effect.NavigateToSessions), effects)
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
    fun laterWeeksAreBookedAlongWithTheFirst() = runTest {
        val weeks = listOf(FUTURE_MS + WEEK_MS, FUTURE_MS + 3 * WEEK_MS)
        bookings.laterWeeks = weeks
        openReview()
        assertEquals(weeks, viewModel.state.value.laterWeeks)
        send(
            BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE),
            BookSessionContract.Intent.OnWeekToggled(weeks[1]),
            BookSessionContract.Intent.OnWeekToggled(weeks[0])
        )
        assertEquals(3, viewModel.state.value.sessionCount)

        // Someone else was faster with one of them.
        bookings.laterWeeks = weeks.take(1)
        bookings.failure = ApiException("taken", code = "LATER_SLOT_TAKEN", httpStatus = 409)
        send(BookSessionContract.Intent.OnBookClicked)
        assertTrue(viewModel.state.value.isReviewing)
        assertEquals(setOf(weeks[0]), viewModel.state.value.pickedWeeks)

        bookings.failure = null
        send(BookSessionContract.Intent.OnBookClicked)
        assertEquals(listOf(weeks.sorted(), weeks.take(1)), bookings.requests.map { it.laterStartsAtEpochMs })
        assertEquals(2, bookings.requestIds.distinct().size)
        assertNotNull(viewModel.state.value.booked)
    }

    @Test
    fun prepaidSessionsAreNotPaidAgain() {
        fun state(prepaid: Int, sessions: Int) = BookSessionContract.State(pickedWeeks = (1L until sessions).toSet(), prepaid = prepaid)

        assertEquals(
            listOf("₹800", "Prepaid", "₹800 each, ₹2,400 in all", "2 prepaid, ₹800 for the rest", "Prepaid"),
            listOf(state(0, 1), state(3, 1), state(0, 3), state(2, 3), state(3, 3)).map { it.costLabel(800) }
        )
        assertEquals(
            listOf(
                "You pay Priya directly. Nothing is charged in the app.",
                "You paid Priya in advance. You'll have no prepaid sessions left after this.",
                "You paid Priya in advance. You'll have 2 left after this."
            ),
            listOf(state(2, 3), state(1, 1), state(3, 1)).map { it.paymentHint("Priya") }
        )
        val prepaid = booking("b1").copy(paid = true, prepaid = true)
        assertEquals("You paid for it in advance.", prepaid.paymentLabel(sessionCount = 1, prepaidCount = 0))
        assertEquals("You paid for them in advance.", prepaid.paymentLabel(sessionCount = 3, prepaidCount = 3))
        assertTrue(prepaid.paymentLabel(sessionCount = 3, prepaidCount = 2).startsWith("The first 2 are prepaid."))
        assertTrue(booking("b1").paymentLabel(sessionCount = 1, prepaidCount = 0).startsWith("You pay "))
        val unknown = prepaid.paymentLabel(sessionCount = 3, prepaidCount = null)
        assertFalse("You pay" in unknown, unknown)
    }

    @Test
    fun whatWasPrepaidIsCountedOnceItIsBooked() = runTest {
        bookings.laterWeeks = listOf(FUTURE_MS + WEEK_MS)
        bookings.prepaid = mapOf("c1" to 1)
        openReview()
        send(BookSessionContract.Intent.OnWeekToggled(FUTURE_MS + WEEK_MS))
        assertEquals(1, viewModel.state.value.prepaidCount)
        // The learner pays in another app and comes back.
        bookings.prepaid = mapOf("c1" to 10)
        send(BookSessionContract.Intent.Load("c1"))
        assertEquals(2, viewModel.state.value.prepaidCount)
        send(BookSessionContract.Intent.OnModeSelected(DeliveryMode.REMOTE), BookSessionContract.Intent.OnBookClicked)
        assertEquals(2, viewModel.state.value.bookedPrepaid)
    }

    @Test
    fun anotherTimeForgetsTheLaterWeeks() = runTest {
        bookings.laterWeeks = listOf(FUTURE_MS + WEEK_MS)
        openReview()
        send(
            BookSessionContract.Intent.OnWeekToggled(FUTURE_MS + WEEK_MS),
            BookSessionContract.Intent.OnBackClicked,
            BookSessionContract.Intent.OnContinueClicked
        )
        assertEquals(2, viewModel.state.value.sessionCount)

        bookings.laterWeeks = listOf(FUTURE_MS + HOUR_MS + WEEK_MS)
        send(
            BookSessionContract.Intent.OnBackClicked,
            BookSessionContract.Intent.OnTimeSelected(FUTURE_MS + HOUR_MS),
            BookSessionContract.Intent.OnContinueClicked
        )
        assertEquals(1, viewModel.state.value.sessionCount)
        assertEquals(bookings.laterWeeks, viewModel.state.value.laterWeeks)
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
        assertNotNull(viewModel.state.value.booked)
    }
}
