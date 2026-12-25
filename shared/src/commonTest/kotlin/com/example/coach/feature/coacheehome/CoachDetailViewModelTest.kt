package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FUTURE_MS
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.signedInAs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoachDetailViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun comingBackAfterBookingShowsTheNewNextFreeTime() = runTest {
        val bookings = FakeBookings()
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            bookings,
            signedInAs(UserRole.COACHEE)
        )
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()
        assertEquals(FUTURE_MS, viewModel.state.value.nextFreeTime)

        bookings.freeTimes -= FUTURE_MS
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()

        assertEquals(FUTURE_MS + HOUR_MS, viewModel.state.value.nextFreeTime)
    }
}
