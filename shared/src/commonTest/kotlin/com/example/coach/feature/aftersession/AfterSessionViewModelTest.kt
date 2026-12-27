package com.example.coach.feature.aftersession

import com.example.coach.core.data.AccountCache
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.booking
import com.example.coach.feature.booking.signedInAs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class AfterSessionViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val store = InMemorySessionStore()
    private val reviews = MockReviewRepository()
    private lateinit var viewModel: AfterSessionViewModel

    /** A coach the mock has no review of, by a session that ended [hoursAgo]. */
    private fun ended(id: String, hoursAgo: Int): Booking =
        booking(id, Clock.System.now().toEpochMilliseconds() - (hoursAgo + 1) * HOUR_MS, upcoming = false).copy(coachId = "new-coach")

    private fun TestScope.openAs(role: UserRole, bookings: FakeBookings) {
        val session = signedInAs(role)
        viewModel = AfterSessionViewModel(bookings, reviews, session, AccountCache(store, session))
        send(AfterSessionContract.Intent.OnShown)
    }

    private fun TestScope.send(intent: AfterSessionContract.Intent) {
        viewModel.handleIntent(intent)
        advanceTimeBy(1_000)
    }

    private val asked get() = viewModel.state.value.session?.id

    @Test
    fun aCoachIsAskedUntilEachSummaryIsWritten() = runTest {
        val bookings = FakeBookings(ended("old", 5), ended("new", 1))
        openAs(UserRole.COACH, bookings)
        assertEquals("new", asked)
        bookings.setSummary("new", "Backhand")
        send(AfterSessionContract.Intent.OnShown)
        assertEquals("old", asked)
        bookings.setSummary("old", "Serve")
        send(AfterSessionContract.Intent.OnShown)
        assertNull(asked)
    }

    @Test
    fun aLearnerIsAskedUntilTheyRatedTheCoach() = runTest {
        openAs(UserRole.COACHEE, FakeBookings(ended("b1", 1)))
        assertEquals("b1", asked)
        val effects = mutableListOf<AfterSessionContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
        send(AfterSessionContract.Intent.OnRated(4))
        assertEquals<List<AfterSessionContract.Effect>>(listOf(AfterSessionContract.Effect.NavigateToRating("t1", 4)), effects)
        reviews.submitReview("new-coach", MockQueriesRepository.SELF_COACHEE_NAME, 4, "")
        send(AfterSessionContract.Intent.OnShown)
        assertNull(asked)
    }

    @Test
    fun nobodyIsAskedAboutCancelledOrOldSessions() = runTest {
        openAs(UserRole.COACH, FakeBookings(ended("cancelled", 1).copy(status = BookingStatus.CANCELLED), ended("old", 49)))
        assertNull(asked)
    }

    @Test
    fun aDismissedSessionStaysAwayAlsoAfterARestart() = runTest {
        val bookings = FakeBookings(ended("old", 5), ended("new", 1))
        openAs(UserRole.COACH, bookings)
        send(AfterSessionContract.Intent.OnDismissed)
        assertNull(asked)
        openAs(UserRole.COACH, bookings)
        assertNull(asked)
    }

    @Test
    fun aPaymentIsNotedAndAFailureSaysSo() = runTest {
        val bookings = FakeBookings(ended("b1", 1))
        openAs(UserRole.COACH, bookings)
        val effects = mutableListOf<AfterSessionContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        bookings.failure = IllegalStateException("offline")
        send(AfterSessionContract.Intent.OnPaidClicked)
        assertIs<AfterSessionContract.Effect.ShowSnackbar>(effects.single())
        assertEquals(false, viewModel.state.value.session?.paid)

        bookings.failure = null
        val pending = CompletableDeferred<Unit>()
        bookings.paidPending = pending
        send(AfterSessionContract.Intent.OnPaidClicked)
        // Coming back to the screen meanwhile doesn't bring back the unpaid one.
        send(AfterSessionContract.Intent.OnShown)
        pending.complete(Unit)
        runCurrent()
        assertEquals(true, viewModel.state.value.session?.paid)
        assertEquals(false, viewModel.state.value.isSavingPaid)
    }
}
