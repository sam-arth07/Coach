package com.example.coach.feature.coachhome

import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.Progress
import com.example.coach.core.session.AccountDataException
import com.example.coach.feature.booking.FakeBookings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoachHomeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aMessageIsNewUntilItsChatIsOpened() = runTest {
        val queries = MockQueriesRepository()
        val home = CoachHomeViewModel(MockCoachProfileRepository(), queries, FakeBookings())
        runCurrent()
        assertEquals(listOf("t3"), home.state.value.unreadThreads.map { it.id })

        queries.messages("t3").first()
        runCurrent()

        assertEquals(emptyList(), home.state.value.unreadThreads)
    }

    /** Keeps a profile on the phone, and loads another one unless [isOffline]. */
    private class KeptProfile(private val profiles: MockCoachProfileRepository = MockCoachProfileRepository()) :
        CoachProfileRepository by profiles {
        var isOffline = true

        override fun savedProfile() = CoachProfile(name = "From earlier", availabilitySet = true)

        override suspend fun ensureLoaded() {
            if (isOffline) throw AccountDataException()
        }
    }

    @Test
    fun theProfileFromEarlierStaysUntilTheNewestLoads() = runTest {
        val profiles = KeptProfile()
        val home = CoachHomeViewModel(profiles, MockQueriesRepository(), FakeBookings())
        runCurrent()
        assertEquals("From earlier", home.state.value.profile?.name)
        assertFalse(home.state.value.isLoading)
        assertNotNull(home.state.value.error)

        profiles.isOffline = false
        home.handleIntent(CoachHomeContract.Intent.Refresh)
        runCurrent()
        assertEquals(profiles.profile.value, home.state.value.profile)
        assertNull(home.state.value.error)
    }

    @Test
    fun aProfileThatAnotherScreenLoadedReplacesTheOneFromEarlier() = runTest {
        val profiles = KeptProfile()
        val home = CoachHomeViewModel(profiles, MockQueriesRepository(), FakeBookings())
        runCurrent()
        assertNotNull(home.state.value.error)

        profiles.update(CoachProfile(name = "Newest"))
        runCurrent()
        assertEquals("Newest", home.state.value.profile?.name)
        assertNull(home.state.value.error)
    }

    @Test
    fun theSwitchMovesAtOnceAndTheLastMoveCounts() = runTest {
        val home = CoachHomeViewModel(MockCoachProfileRepository(), MockQueriesRepository(), FakeBookings())
        runCurrent()
        fun isOn() = home.state.value.profile?.availabilitySet

        home.handleIntent(CoachHomeContract.Intent.OnAvailabilityToggled)
        assertEquals(true, isOn())
        runCurrent()
        // While the first move is being saved.
        home.handleIntent(CoachHomeContract.Intent.OnAvailabilityToggled)
        assertEquals(false, isOn())
        advanceTimeBy(5_000)
        assertEquals(false, isOn())
    }

    @Test
    fun theSwitchGoesTheOtherWayFromWhatItShows() = runTest {
        val profiles = KeptProfile()
        val home = CoachHomeViewModel(profiles, MockQueriesRepository(), FakeBookings())
        runCurrent()

        // It shows "on" from earlier, and is off by now.
        profiles.isOffline = false
        home.handleIntent(CoachHomeContract.Intent.OnAvailabilityToggled)
        advanceTimeBy(5_000)
        assertFalse(profiles.profile.value.availabilitySet)
        assertEquals(profiles.profile.value, home.state.value.profile)
    }

    @Test
    fun progressShowsFromTheFirstSession() = runTest {
        val bookings = FakeBookings()
        val home = CoachHomeViewModel(MockCoachProfileRepository(), MockQueriesRepository(), bookings)
        runCurrent()
        assertNull(home.state.value.progress)

        bookings.progress.value = Progress(sessions = 1, minutes = 60, people = 1)
        runCurrent()
        assertEquals(1, home.state.value.progress?.sessions)
    }

    @Test
    fun theNextStepIsFirstWhatKeepsTheCoachOutOfTheLists() {
        val empty = CoachProfile()
        assertEquals(ProfileSection.PRICING, empty.nextStep?.section)

        val listable = empty.copy(pricePerSession = 500, deliveryMode = DeliveryMode.REMOTE)
        assertEquals(ProfileSection.PHOTOS, listable.nextStep?.section)
    }
}
