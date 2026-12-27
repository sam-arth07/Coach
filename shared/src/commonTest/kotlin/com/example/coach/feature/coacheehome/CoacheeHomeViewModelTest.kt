package com.example.coach.feature.coacheehome

import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockSavedCoachRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.QueryThread
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FUTURE_MS
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.booking
import com.example.coach.feature.booking.signedInAs
import com.example.coach.feature.booking.toRepeat
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoacheeHomeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeCoaches : CoachRepository by MockCoachRepository(MockCoachProfileRepository()) {
        var coaches = listOf(
            coach("delhi", "Saket, Delhi", DeliveryMode.IN_PERSON),
            coach("delhi2", " saket, delhi", DeliveryMode.BOTH),
            coach("mumbai", "Bandra, Mumbai", DeliveryMode.IN_PERSON),
            coach("online", "Online", DeliveryMode.REMOTE)
        )
        val searches = mutableListOf<String>()
        var isOffline = false

        override suspend fun getRankedCoaches(categoryId: String?) = if (isOffline) error("offline") else coaches

        /** What the phone kept from earlier. */
        var saved = emptyList<Coach>()

        override fun savedCoaches() = saved

        override suspend fun searchCoaches(query: String): List<Coach> {
            searches += query
            if (isOffline) error("offline")
            return coaches.take(1)
        }
    }

    private val repository = FakeCoaches()

    private val savedCoaches = MockSavedCoachRepository()

    private fun TestScope.loadedHome(
        session: SessionManager = SessionManager(FakeAuthClient(), FakeUserRepository(), InMemorySessionStore(), backgroundScope),
        bookings: FakeBookings = FakeBookings()
    ): CoacheeHomeViewModel {
        val home = CoacheeHomeViewModel(
            repository,
            session,
            MockCoacheeProfileRepository(),
            MockQueriesRepository(),
            bookings,
            savedCoaches
        )
        advanceTimeBy(5_000)
        return home
    }

    private fun CoacheeHomeViewModel.shownIds() = state.value.filteredCoaches.map { it.id }

    @Test
    fun everyCoachIsShownUntilAPlaceIsPicked() = runTest {
        val home = loadedHome()

        assertEquals(listOf("delhi", "delhi2", "mumbai", "online"), home.shownIds())
        assertEquals(
            listOf(CoachLocation("Saket, Delhi", 2), CoachLocation("Bandra, Mumbai", 1)),
            home.state.value.locations
        )

        home.handleIntent(CoacheeHomeContract.Intent.OnLocationSelected("Bandra, Mumbai"))
        // delhi2 also teaches online.
        assertEquals(listOf("delhi2", "mumbai", "online"), home.shownIds())
    }

    @Test
    fun coachesFromEarlierStayUntilTheNewestLoad() = runTest {
        repository.saved = repository.coaches.take(1)
        repository.isOffline = true
        val home = loadedHome()
        assertEquals(listOf("delhi"), home.shownIds())
        assertEquals("offline", home.state.value.error)
        assertTrue(home.state.value.isSaved)
        assertFalse(home.state.value.isLoading)

        repository.isOffline = false
        home.handleIntent(CoacheeHomeContract.Intent.Refresh)
        advanceTimeBy(5_000)
        assertEquals(repository.coaches.map { it.id }, home.shownIds())
        assertNull(home.state.value.error)
        assertFalse(home.state.value.isSaved)
    }

    @Test
    fun aLearnerWithNothingBookedIsOfferedAnotherSession() = runTest {
        val yesterday = Clock.System.now().toEpochMilliseconds() - 24 * HOUR_MS
        val bookings = FakeBookings(
            booking("last", yesterday, upcoming = false),
            booking("other", yesterday - 24 * HOUR_MS, upcoming = false).copy(coachId = "c2"),
            // Last, because the fake has two on a page.
            booking("next")
        )
        bookings.prepaid = mapOf("c1" to 3)
        val home = loadedHome(signedInAs(UserRole.COACHEE), bookings)
        assertNull(home.state.value.sessionToRepeat)

        bookings.nextFree.value = mapOf("c1" to NextFree(FUTURE_MS))
        bookings.cancel("next", "")
        advanceTimeBy(5_000)
        assertEquals("last", home.state.value.sessionToRepeat?.id)
        assertEquals(mapOf("c1" to 3), home.state.value.prepaid)

        // The coach counts new ones while nothing is booked, and the sessions are asked for again.
        bookings.prepaid = mapOf("c1" to 10)
        bookings.all.value = bookings.all.value.reversed()
        advanceTimeBy(5_000)
        assertEquals(mapOf("c1" to 10), home.state.value.prepaid)

        // The coach has no free time, or paused. Then another one may still have.
        bookings.nextFree.value = mapOf("c2" to NextFree(FUTURE_MS))
        advanceTimeBy(5_000)
        assertEquals("other", home.state.value.sessionToRepeat?.id)
        bookings.nextFree.value = emptyMap()
        advanceTimeBy(5_000)
        assertNull(home.state.value.sessionToRepeat)
        bookings.nextFree.value = mapOf("c1" to NextFree(FUTURE_MS))
        advanceTimeBy(5_000)
        assertEquals("last", home.state.value.sessionToRepeat?.id)
    }

    @Test
    fun onlyARecentSessionThatTheLearnerDidntCancelIsOfferedAgain() {
        val now = Instant.fromEpochMilliseconds(FUTURE_MS)
        fun session(daysAgo: Int) = booking("$daysAgo", FUTURE_MS - daysAgo * 24 * HOUR_MS, upcoming = false)
        fun List<Booking>.lastToRepeat(now: Instant) = toRepeat(now).firstOrNull()

        assertEquals("7", listOf(session(14), session(7)).lastToRepeat(now)?.id)
        assertEquals("7", listOf(session(1).copy(accountDeleted = true), session(7)).lastToRepeat(now)?.id)
        assertEquals("7", listOf(session(1).copy(status = BookingStatus.CANCELLED), session(7)).lastToRepeat(now)?.id)
        // One the coach cancelled needs a new time, also if it would only be next week.
        val cancelled = session(-7).copy(status = BookingStatus.CANCELLED, cancelledByCoach = true)
        assertEquals("-7", listOf(cancelled, session(0)).lastToRepeat(now)?.id)
        // Unless they already had another one instead, a few days before it.
        val soon = session(-2).copy(status = BookingStatus.CANCELLED, cancelledByCoach = true)
        assertEquals("1", listOf(soon, session(1)).lastToRepeat(now)?.id)
        assertEquals("-2", listOf(soon, session(1).copy(coachId = "other")).lastToRepeat(now)?.id)
        assertEquals("7", listOf(cancelled.copy(cancelledByCoach = false), session(7)).lastToRepeat(now)?.id)
        assertNull(listOf(cancelled.copy(startsAtEpochMs = session(8).startsAtEpochMs)).lastToRepeat(now))
        assertNull(listOf(session(40)).lastToRepeat(now))
        assertNull(emptyList<Booking>().lastToRepeat(now))
    }

    @Test
    fun coachesFromTheChatsAreShownOnceWithTheirPhoto() {
        fun thread(id: String, coachId: String, isGone: Boolean = false) = QueryThread(
            id = id,
            coachId = coachId,
            coachName = "Asha Rao",
            coacheeName = "You",
            lastMessagePreview = "",
            lastMessageAtEpochMs = 0,
            accountDeleted = isGone
        )
        val state = CoacheeHomeContract.State(
            allCoaches = listOf(coach("a", "Delhi", DeliveryMode.REMOTE).copy(photoUrl = "photo")),
            threads = listOf(thread("t1", "a"), thread("t2", "a"), thread("t3", "gone", isGone = true), thread("t4", "b"))
        )

        assertEquals(listOf("a" to "photo", "b" to null), state.myCoaches.map { it.id to it.photoUrl })
        assertEquals("Asha", state.myCoaches.first().firstName)
    }

    @Test
    fun aPlaceWithNoCoachesLeftIsDropped() = runTest {
        val home = loadedHome()
        home.handleIntent(CoacheeHomeContract.Intent.OnLocationSelected("Bandra, Mumbai"))

        repository.coaches = repository.coaches.filter { it.id != "mumbai" }
        home.handleIntent(CoacheeHomeContract.Intent.Refresh)
        advanceTimeBy(5_000)

        assertNull(home.state.value.selectedLocation)
        assertEquals(listOf("delhi", "delhi2", "online"), home.shownIds())
    }

    @Test
    fun searchWaitsForAPauseInTyping() = runTest {
        val home = loadedHome()
        listOf("g", "gu", "guitar ").forEach {
            home.handleIntent(CoacheeHomeContract.Intent.OnSearchQueryChanged(it))
            advanceTimeBy(100)
        }
        assertTrue(home.state.value.isSearching)
        advanceTimeBy(1_000)

        assertEquals(listOf("guitar"), repository.searches)
        assertFalse(home.state.value.isSearching)
        assertEquals(1, home.state.value.searchResults.size)
    }

    @Test
    fun failedSearchIsNotShownAsNoResultsAndCanBeRetried() = runTest {
        val home = loadedHome()
        repository.isOffline = true
        home.handleIntent(CoacheeHomeContract.Intent.OnSearchQueryChanged("guitar"))
        advanceTimeBy(1_000)
        assertTrue(home.state.value.searchFailed)

        repository.isOffline = false
        home.handleIntent(CoacheeHomeContract.Intent.OnSearchRetried)
        advanceTimeBy(1_000)
        assertFalse(home.state.value.searchFailed)
        assertEquals(1, home.state.value.searchResults.size)
    }

    @Test
    fun greetingReadsNaturallyWithAndWithoutAName() {
        val guest = CoacheeHomeContract.State()
        assertEquals("Hey there!", guest.greeting)
        assertEquals("What are you looking to level up on?", guest.headline)

        val named = CoacheeHomeContract.State(userName = " Asha Rao ")
        assertEquals("Hey, Asha Rao!", named.greeting)
        assertEquals("Asha, what’re you looking to level up on?", named.headline)
    }

    @Test
    fun savedCoachesCanBeShownOnTheirOwnAndFiltered() = runTest {
        val home = loadedHome(signedInAs(UserRole.COACHEE))
        listOf("mumbai", "online").forEach { id ->
            home.handleIntent(CoacheeHomeContract.Intent.OnSaveClicked(repository.coaches.first { it.id == id }))
            advanceTimeBy(100)
        }
        home.handleIntent(CoacheeHomeContract.Intent.OnSavedChipClicked)
        assertEquals(listOf("online", "mumbai"), home.shownIds())

        home.handleIntent(CoacheeHomeContract.Intent.OnLocationSelected("Saket, Delhi"))
        assertEquals(listOf("online"), home.shownIds())

        home.handleIntent(CoacheeHomeContract.Intent.OnSaveClicked(home.state.value.filteredCoaches.first()))
        advanceTimeBy(100)
        assertEquals(setOf("mumbai"), home.state.value.savedIds)
        assertEquals(emptyList(), home.shownIds())
    }

    @Test
    fun guestIsAskedToSignInToSave() = runTest {
        val home = loadedHome()
        val effects = async { home.effect.take(2).toList() }
        advanceTimeBy(100)
        home.handleIntent(CoacheeHomeContract.Intent.OnSaveClicked(repository.coaches.first()))

        assertEquals(CoacheeHomeContract.Effect.NavigateToWelcome, effects.await().last())
        assertEquals(emptyList(), savedCoaches.saved.value)
    }
}

private fun coach(id: String, location: String, mode: DeliveryMode) = Coach(
    id = id,
    name = id,
    categoryIds = emptyList(),
    deliveryMode = mode,
    pricePerSession = 500,
    experienceYears = 1,
    bio = "",
    location = location
)
