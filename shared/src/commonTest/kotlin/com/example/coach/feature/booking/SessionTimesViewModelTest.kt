package com.example.coach.feature.booking

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.link.coachPageUrl
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.OwnTime
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.time.startLabel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SessionTimesViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val bookings = FakeBookings()
    private val profiles = MockCoachProfileRepository()
    private val auth = FakeAuthClient(AuthState.SignedIn("coach-1", null))
    private lateinit var viewModel: SessionTimesViewModel

    private fun TestScope.open() {
        val users = FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH))
        val session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        runCurrent()
        viewModel = SessionTimesViewModel(bookings, session, users, profiles)
        viewModel.handleIntent(SessionTimesContract.Intent.Load)
        runCurrent()
    }

    /** What is shared, or null. */
    private fun TestScope.share(): String? {
        val effects = mutableListOf<SessionTimesContract.Effect>()
        val collecting = backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
        viewModel.handleIntent(SessionTimesContract.Intent.OnShareClicked)
        advanceTimeBy(1_000)
        collecting.cancel()
        return (effects.singleOrNull() as? SessionTimesContract.Effect.ShareText)?.text
    }

    private suspend fun MockCoachProfileRepository.setListed(isListed: Boolean) =
        update(profile.value.copy(pricePerSession = 800, deliveryMode = DeliveryMode.REMOTE, availabilitySet = isListed))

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
        assertTrue(viewModel.state.value.pending.isEmpty())
    }

    @Test
    fun aTimeThatWasJustBookedDisappears() = runTest {
        open()
        bookings.failure = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        bookings.freeTimes -= FUTURE_MS
        tapFirst()

        assertEquals(FUTURE_MS + HOUR_MS, first().startsAtEpochMs)
    }

    @Test
    fun aQueuedTapIsNotSavedForWhoSignedInMeanwhile() = runTest {
        open()
        val saving = CompletableDeferred<Unit>()
        bookings.closePending = saving
        tapFirst()
        viewModel.handleIntent(SessionTimesContract.Intent.OnTimeClicked(viewModel.state.value.shownTimes[1]))
        runCurrent()

        auth.state.value = AuthState.SignedIn("coach-2", null)
        runCurrent()
        saving.complete(Unit)
        runCurrent()

        assertEquals(setOf(FUTURE_MS), bookings.closed)
    }

    @Test
    fun sharingHasOnlyWhatCanBeBooked() = runTest {
        open()
        tapFirst()
        // Somebody books one while the screen is open.
        bookings.freeTimes -= FUTURE_MS + HOUR_MS
        profiles.setListed(true)
        val open = listOf(FUTURE_MS + 48 * HOUR_MS)
        assertEquals(freeTimesText(open, coachPageUrl("1"), TimeZone.currentSystemDefault()), share())

        // A paused coach's page has nothing to book.
        profiles.setListed(false)
        assertEquals(freeTimesText(open, null, TimeZone.currentSystemDefault()), share())

        bookings.freeTimes = emptyList()
        assertNull(share())
        assertFalse(viewModel.state.value.isPreparingShare)
    }

    @Test
    fun theMessageHasTheTimesOfEachDay() {
        val times = listOf(7.0, 8.5, 17.0, 48.0).map { FUTURE_MS + (it * HOUR_MS).toLong() }
        assertEquals(
            "I'm free for a session at these times:\n\n" +
                "Fri 1 Jan: 7, 8:30 AM, 5 PM\nSun 3 Jan: 12 AM\n\nBook yours here: url",
            freeTimesText(times, "url", TimeZone.UTC)
        )
    }

    @Test
    fun aFailureNamesTheTime() {
        val time = 0L.startLabel(TimeZone.UTC)
        val taken = ApiException("taken", code = "SLOT_TAKEN", httpStatus = 409)
        assertEquals("$time was just booked or has passed", notSavedMessage(taken, 0, TimeZone.UTC))
        assertEquals("Couldn't save $time. Try again.", notSavedMessage(ApiException("offline"), 0, TimeZone.UTC))
    }
}
