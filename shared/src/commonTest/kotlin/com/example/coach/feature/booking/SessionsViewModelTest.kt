package com.example.coach.feature.booking

import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.MockLearnerRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.PastSummary
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The list of sessions and the page of one session. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionsViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val past = (1..3).map { booking("p$it", startsAt = it * HOUR_MS, upcoming = false) }

    @Test
    fun sessionThatWasCancelledMovesToThePast() = runTest {
        val bookings = FakeBookings(booking("b1"), booking("b2"))
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACHEE))
        runCurrent()
        assertEquals(listOf("b1", "b2"), viewModel.state.value.upcoming?.map { it.id })
        assertEquals(emptyList(), viewModel.state.value.past)

        bookings.cancel("b1", "")
        runCurrent()

        assertEquals(listOf("b2"), viewModel.state.value.upcoming?.map { it.id })
        assertEquals(listOf("b1"), viewModel.state.value.past?.map { it.id })
    }

    @Test
    fun pastSessionsLoadInPages() = runTest {
        val viewModel = SessionsViewModel(FakeBookings(*past.toTypedArray()), signedInAs(UserRole.COACH))
        runCurrent()
        assertTrue(viewModel.state.value.hasMorePast)

        viewModel.handleIntent(SessionsContract.Intent.OnShowMoreClicked)
        runCurrent()

        assertEquals(3, viewModel.state.value.past?.size)
        assertFalse(viewModel.state.value.hasMorePast)
        assertFalse(viewModel.state.value.isLoadingMore)
    }

    @Test
    fun aCoachSeesWhoStillHasToPay() = runTest {
        val bookings = FakeBookings(*past.toTypedArray())
        val sessions = SessionsViewModel(bookings, signedInAs(UserRole.COACH))
        val detail = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        detail.handleIntent(SessionDetailContract.Intent.Load("p1"))
        runCurrent()
        assertEquals(3, sessions.state.value.earnings?.unpaidSessions)

        detail.handleIntent(SessionDetailContract.Intent.OnPaidChanged(true))
        assertTrue(detail.state.value.isPaid)
        runCurrent()

        assertTrue(detail.state.value.isPaid && detail.state.value.savingPaid == null)
        assertEquals(true, sessions.state.value.past?.first { it.id == "p1" }?.paid)
        assertEquals(1600L, sessions.state.value.earnings?.unpaidAmount)

        sessions.handleIntent(SessionsContract.Intent.OnUnpaidOnlyChanged(true))
        runCurrent()
        assertEquals(listOf("p2", "p3"), sessions.state.value.past?.map { it.id })

        bookings.setPaid("p2", true)
        runCurrent()
        assertEquals(listOf("p3"), sessions.state.value.past?.map { it.id })
        assertFalse(sessions.state.value.hasMorePast)

        bookings.setPaid("p2", false)
        runCurrent()
        assertEquals(listOf("p2", "p3"), sessions.state.value.past?.map { it.id })
    }

    @Test
    fun aNoteIsSavedEvenIfTheCoachLeavesRightAway() = runTest {
        val bookings = FakeBookings(*past.toTypedArray())
        val sessions = SessionsViewModel(bookings, signedInAs(UserRole.COACH))
        val detail = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        detail.handleIntent(SessionDetailContract.Intent.Load("p1"))
        runCurrent()
        val connection = Job()
        bookings.paidPending = connection

        detail.handleIntent(SessionDetailContract.Intent.OnPaidChanged(true))
        runCurrent()
        detail.viewModelScope.cancel()
        connection.complete()
        runCurrent()

        assertEquals(true, sessions.state.value.past?.first { it.id == "p1" }?.paid)
    }

    @Test
    fun aNoteThatWasNotSavedIsTakenBack() = runTest {
        val bookings = FakeBookings(past.first())
        val detail = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        detail.handleIntent(SessionDetailContract.Intent.Load("p1"))
        runCurrent()
        bookings.failure = IllegalStateException("offline")

        detail.handleIntent(SessionDetailContract.Intent.OnPaidChanged(true))
        runCurrent()

        assertFalse(detail.state.value.isPaid)
    }

    @Test
    fun failedLoadCanBeRetried() = runTest {
        val bookings = FakeBookings(booking("b1"))
        bookings.failure = IllegalStateException("offline")
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACHEE))
        runCurrent()
        assertEquals("offline", viewModel.state.value.error)

        bookings.failure = null
        viewModel.handleIntent(SessionsContract.Intent.OnRetryClicked)
        runCurrent()

        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun cancellingSendsTheReasonAndShowsTheResult() = runTest {
        val bookings = FakeBookings(booking("b1"))
        val viewModel = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        viewModel.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        assertTrue(viewModel.state.value.canCancel)

        viewModel.handleIntent(SessionDetailContract.Intent.OnCancelClicked)
        viewModel.handleIntent(SessionDetailContract.Intent.OnCancelReasonChanged(" I'm unwell "))
        viewModel.handleIntent(SessionDetailContract.Intent.OnCancelConfirmed)
        runCurrent()

        val state = viewModel.state.value
        assertEquals("I'm unwell", bookings.cancelReason)
        assertEquals(BookingStatus.CANCELLED, state.booking?.status)
        assertFalse(state.isConfirmingCancel || state.isCancelling || state.canCancel)

        val effect = async { viewModel.effect.first() }
        runCurrent()
        assertTrue(state.canSuggestTime)
        viewModel.handleIntent(SessionDetailContract.Intent.OnSuggestTimeClicked)
        val session = assertNotNull(state.booking)
        assertEquals<SessionDetailContract.Effect>(
            SessionDetailContract.Effect.NavigateToSuggestTime(session.threadId, session.coachId, session.coacheeName),
            effect.await()
        )
    }

    @Test
    fun onlyTheFirstOfSeveralNewSessionsIsForAWelcome() = runTest {
        val bookings = FakeBookings(booking("week1"), booking("week2", FUTURE_MS + 7 * 24 * HOUR_MS))
        suspend fun canWelcome(id: String): Boolean {
            val detail = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
            detail.handleIntent(SessionDetailContract.Intent.Load(id))
            advanceTimeBy(1_000)
            return detail.state.value.canWelcome
        }
        assertTrue(canWelcome("week1"))
        assertFalse(canWelcome("week2"))
    }

    @Test
    fun refusedCancelSaysWhyAndKeepsTheSession() = runTest {
        val bookings = FakeBookings(booking("b1"))
        val viewModel = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        val effects = mutableListOf<SessionDetailContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        viewModel.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        bookings.failure = ApiException("it has started", code = "SESSION_STARTED", httpStatus = 409)

        viewModel.handleIntent(SessionDetailContract.Intent.OnCancelConfirmed)
        runCurrent()

        assertEquals("it has started", (effects.single() as SessionDetailContract.Effect.ShowSnackbar).message)
        assertNotNull(viewModel.state.value.booking)
        assertFalse(viewModel.state.value.isCancelling)
    }

    @Test
    fun aCoachWhoIsIllTakesTheDayOff() = runTest {
        // 23:00 and 01:00 in Kolkata, which are the same day in UTC.
        val lateStart = FUTURE_MS + 17 * HOUR_MS + HOUR_MS / 2
        val bookings = FakeBookings(booking("late", lateStart), booking("next", lateStart + 2 * HOUR_MS))
        bookings.hours = BookingHours("Asia/Kolkata", 60)
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACH))
        viewModel.handleIntent(SessionsContract.Intent.OnShown)
        runCurrent()

        viewModel.handleIntent(SessionsContract.Intent.OnTakeDayOffClicked(lateStart))
        assertEquals(SessionsContract.DayOff(LocalDate(2100, 1, 1), sessions = 1), viewModel.state.value.dayOff)

        // A failure keeps the reason for another try.
        viewModel.handleIntent(SessionsContract.Intent.OnDayOffReasonChanged(" I'm unwell "))
        bookings.failure = ApiException("no connection")
        viewModel.handleIntent(SessionsContract.Intent.OnDayOffConfirmed)
        runCurrent()
        assertNull(viewModel.state.value.dayOff)
        assertEquals(" I'm unwell ", viewModel.state.value.dayOffReason)

        bookings.failure = null
        viewModel.handleIntent(SessionsContract.Intent.OnTakeDayOffClicked(lateStart))
        viewModel.handleIntent(SessionsContract.Intent.OnDayOffConfirmed)
        runCurrent()
        assertEquals("I'm unwell", bookings.cancelReason)
        assertEquals(listOf(LocalDate(2100, 1, 1)), bookings.daysOff)
        assertEquals(listOf("next"), viewModel.state.value.upcoming?.map { it.id })
        assertEquals("", viewModel.state.value.dayOffReason)
        assertNull(viewModel.state.value.dayOff)

        // They changed the zone of their hours and came back.
        bookings.hours = BookingHours("UTC", 60)
        viewModel.handleIntent(SessionsContract.Intent.OnShown)
        runCurrent()
        assertEquals(TimeZone.of("UTC"), viewModel.state.value.hoursTimeZone)

        // Without a connection there is no zone to trust, until the list loads again.
        bookings.failure = ApiException("no connection")
        viewModel.handleIntent(SessionsContract.Intent.OnShown)
        runCurrent()
        assertNull(viewModel.state.value.hoursTimeZone)
        bookings.failure = null
        viewModel.handleIntent(SessionsContract.Intent.OnRetryClicked)
        runCurrent()
        assertEquals(TimeZone.of("UTC"), viewModel.state.value.hoursTimeZone)
    }

    @Test
    fun theLearnerChangesTheirNoteUntilTheSessionStarts() = runTest {
        val bookings = FakeBookings(booking("b1"), *past.toTypedArray())
        val learner = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACHEE))
        val coach = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        listOf(learner, coach).forEach { it.handleIntent(SessionDetailContract.Intent.Load("b1")) }
        runCurrent()
        assertTrue(learner.state.value.canChangeNote)
        assertFalse(coach.state.value.canChangeNote)

        // A failure keeps what they typed, for another try.
        bookings.noteFailure = ApiException("no connection")
        learner.handleIntent(SessionDetailContract.Intent.OnChangeNoteClicked)
        learner.handleIntent(SessionDetailContract.Intent.OnNoteChanged(" My knee hurts "))
        learner.handleIntent(SessionDetailContract.Intent.OnNoteSaved)
        runCurrent()
        assertEquals(" My knee hurts ", learner.state.value.noteText)
        assertFalse(learner.state.value.isEditingNote || learner.state.value.isSavingNote)

        bookings.noteFailure = null
        learner.handleIntent(SessionDetailContract.Intent.OnChangeNoteClicked)
        learner.handleIntent(SessionDetailContract.Intent.OnNoteSaved)
        runCurrent()
        assertEquals("My knee hurts", coach.state.value.booking?.note)
        assertNull(learner.state.value.noteDraft)
        assertFalse(learner.state.value.isEditingNote)

        learner.handleIntent(SessionDetailContract.Intent.Load("p1"))
        runCurrent()
        assertFalse(learner.state.value.canChangeNote)
    }

    @Test
    fun onlyTheLearnerBooksAgainOnceASessionIsOver() = runTest {
        val bookings = FakeBookings(booking("b1"), *past.toTypedArray())
        val learner = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACHEE))
        val effects = mutableListOf<SessionDetailContract.Effect>()
        backgroundScope.launch { learner.effect.collect { effects += it } }
        learner.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        assertFalse(learner.state.value.canBookAgain)

        bookings.cancel("b1", "")
        runCurrent()
        assertTrue(learner.state.value.canBookAgain)
        learner.handleIntent(SessionDetailContract.Intent.OnBookAgainClicked(FUTURE_MS))
        runCurrent()
        val coachId = assertNotNull(learner.state.value.booking).coachId
        assertEquals<List<SessionDetailContract.Effect>>(
            listOf(SessionDetailContract.Effect.NavigateToBookSession(coachId, FUTURE_MS)),
            effects
        )

        val coach = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACH))
        coach.handleIntent(SessionDetailContract.Intent.Load("p1"))
        runCurrent()
        assertFalse(coach.state.value.canBookAgain)
    }

    @Test
    fun onlyTheLearnerMovesASessionThatIsStillToCome() = runTest {
        fun state(isCoachView: Boolean, booking: Booking) =
            SessionDetailContract.State(isCoachView = isCoachView, booking = booking)
        assertTrue(state(isCoachView = false, booking("b1")).canMove)
        assertFalse(state(isCoachView = true, booking("b1")).canMove)
        assertFalse(state(isCoachView = false, past.first()).canMove)
        assertFalse(state(isCoachView = false, booking("b1").copy(accountDeleted = true)).canMove)
    }

    @Test
    fun aSessionAheadSaysWhatIsMissingToGetThere() {
        fun state(booking: Booking) = SessionDetailContract.State(booking = booking)
        val online = booking("b1")
        val inPerson = online.copy(deliveryMode = DeliveryMode.IN_PERSON)
        assertTrue(state(online).needsLink)
        assertFalse(state(online).needsAddress)
        assertFalse(state(online.copy(meetingLink = "https://meet.google.com/abc-defg-hij")).needsLink)
        assertTrue(state(inPerson).needsAddress)
        assertFalse(state(inPerson).needsLink)
        assertFalse(state(inPerson.copy(address = "12 MG Road")).needsAddress)
        assertFalse(state(inPerson.copy(upcoming = false)).needsAddress)
        assertFalse(state(online.copy(accountDeleted = true)).needsLink)
    }

    @Test
    fun onlyTheLearnerRatesAndOnlyAfterwards() = runTest {
        val done = booking("b1", startsAt = 0, upcoming = false)
        fun state(isCoachView: Boolean, booking: Booking) =
            SessionDetailContract.State(isCoachView = isCoachView, booking = booking)
        assertTrue(state(isCoachView = false, done).canRate)
        assertFalse(state(isCoachView = true, done).canRate)
        assertFalse(state(isCoachView = false, booking("b2")).canRate)
        assertFalse(state(isCoachView = false, done.copy(status = BookingStatus.CANCELLED)).canRate)
    }

    @Test
    fun onlyTheCoachWritesASummaryAndOnlyOnceItStarted() {
        val done = booking("b1", startsAt = 0, upcoming = false)
        fun canWrite(booking: Booking, isCoachView: Boolean = true) =
            SessionDetailContract.State(isCoachView = isCoachView, booking = booking).canWriteSummary
        assertTrue(canWrite(done))
        assertFalse(canWrite(done, isCoachView = false))
        assertFalse(canWrite(booking("b2")))
        assertFalse(canWrite(done.copy(status = BookingStatus.CANCELLED)))
        assertFalse(canWrite(done.copy(accountDeleted = true)))
    }

    @Test
    fun aSummaryShowsInTheListWithoutLosingThePlace() = runTest {
        val bookings = FakeBookings(*past.toTypedArray())
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACH))
        listOf(SessionsContract.Intent.OnUnpaidOnlyChanged(true), SessionsContract.Intent.OnShowMoreClicked).forEach {
            runCurrent()
            viewModel.handleIntent(it)
        }
        runCurrent()

        bookings.setSummary("p1", "Backhand")
        runCurrent()

        assertEquals(listOf("Backhand", "", ""), viewModel.state.value.past?.map { it.summary })
    }

    @Test
    fun aSummaryTheCoachJustWroteReachesTheLearnersList() = runTest {
        val bookings = FakeBookings(*past.toTypedArray())
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACHEE))
        runCurrent()

        bookings.loaded.emit(past.first().copy(summary = "Backhand"))
        runCurrent()

        assertEquals(listOf("Backhand", ""), viewModel.state.value.past?.map { it.summary })
    }

    @Test
    fun savedSessionsStayUntilTheNewestLoad() = runTest {
        val bookings = FakeBookings(booking("b1"), booking("old", upcoming = false))
        bookings.saved = listOf(booking("b1"), booking("cancelled"))
        bookings.failure = IllegalStateException("offline")
        val viewModel = SessionsViewModel(bookings, signedInAs(UserRole.COACHEE))
        runCurrent()
        assertEquals(bookings.saved, viewModel.state.value.upcoming)
        assertTrue(viewModel.state.value.isOutOfDate)
        assertNull(viewModel.state.value.error)

        bookings.failure = null
        bookings.refresh()
        runCurrent()
        assertEquals(listOf("b1"), viewModel.state.value.upcoming?.map { it.id })
        assertEquals(listOf("old"), viewModel.state.value.past?.map { it.id })
        assertFalse(viewModel.state.value.isOutOfDate)
    }

    @Test
    fun aSavedSessionOpensWithoutAConnection() = runTest {
        val bookings = FakeBookings(booking("b1"))
        bookings.saved = listOf(booking("b1"))
        bookings.failure = IllegalStateException("offline")
        val viewModel = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACHEE))
        viewModel.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        assertEquals("b1", viewModel.state.value.booking?.id)
        assertTrue(viewModel.state.value.isOutOfDate)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun earlierSummariesLoadInPages() = runTest {
        val bookings = FakeBookings(booking("b1"))
        bookings.earlierSummaries = (1..3).map { PastSummary("p$it", startsAtEpochMs = -it * HOUR_MS, "Lesson $it") }
        val viewModel = SessionDetailViewModel(bookings, MockLearnerRepository(), signedInAs(UserRole.COACHEE))
        viewModel.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        assertEquals(2, viewModel.state.value.earlierSummaries.size)
        assertEquals(3, viewModel.state.value.earlierTotal)

        viewModel.handleIntent(SessionDetailContract.Intent.OnMoreEarlierClicked)
        runCurrent()
        assertEquals(bookings.earlierSummaries, viewModel.state.value.earlierSummaries)
        assertFalse(viewModel.state.value.isLoadingEarlier)

        // Coming back to the page doesn't fold them again.
        viewModel.handleIntent(SessionDetailContract.Intent.Load("b1"))
        runCurrent()
        assertEquals(bookings.earlierSummaries, viewModel.state.value.earlierSummaries)
    }

    @Test
    fun theCoachSeesTheirNoteAndTheLearnerDoesNot() = runTest {
        val learners = MockLearnerRepository()
        learners.saveNote("t1", "Beginner")
        val coach = SessionDetailViewModel(FakeBookings(booking("b1")), learners, signedInAs(UserRole.COACH))
        coach.handleIntent(SessionDetailContract.Intent.Load("b1"))
        advanceUntilIdle()
        assertEquals("Beginner", coach.state.value.learner?.note)

        learners.saveNote("t1", "Works on the backhand")
        coach.handleIntent(SessionDetailContract.Intent.Load("b1"))
        advanceUntilIdle()
        assertEquals("Works on the backhand", coach.state.value.learner?.note)

        val learner = SessionDetailViewModel(FakeBookings(booking("b1")), learners, signedInAs(UserRole.COACHEE))
        learner.handleIntent(SessionDetailContract.Intent.Load("b1"))
        advanceUntilIdle()
        assertNull(learner.state.value.learner)
    }
}
