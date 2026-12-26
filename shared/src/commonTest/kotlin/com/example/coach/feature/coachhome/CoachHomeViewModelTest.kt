package com.example.coach.feature.coachhome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.Progress
import com.example.coach.feature.booking.FakeBookings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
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
