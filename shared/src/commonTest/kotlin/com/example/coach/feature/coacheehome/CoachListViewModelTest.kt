package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockSavedCoachRepository
import com.example.coach.core.model.NextFree
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FakeBookings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoachListViewModelTest {
    private val bookings = FakeBookings()
    private val saved = MockSavedCoachRepository()
    private val auth = FakeAuthClient()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModel(role: UserRole): CoachListViewModel {
        val users = FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE))
        val session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        session.selectRole(role)
        return CoachListViewModel(MockCoachRepository(MockCoachProfileRepository()), bookings, saved, session)
            .also { it.handleIntent(CoachListContract.Intent.Load(null)) }
    }

    @Test
    fun aHeartSavesTheCoachAndTakesThemOffAgain() = runTest {
        val list = viewModel(UserRole.COACHEE)
        auth.verifyOtp("123456")
        advanceUntilIdle()
        val coach = list.state.value.coaches.first()

        list.handleIntent(CoachListContract.Intent.OnSaveClicked(coach))
        runCurrent()
        assertEquals(setOf(coach.id), list.state.value.savedIds)

        list.handleIntent(CoachListContract.Intent.OnSaveClicked(coach))
        runCurrent()
        assertTrue(list.state.value.savedIds.isEmpty())
    }

    @Test
    fun theListFollowsWhoIsFreeSoonest() = runTest {
        val list = viewModel(UserRole.GUEST)
        advanceUntilIdle()
        val ids = list.state.value.filteredCoaches.map { it.id }
        list.handleIntent(CoachListContract.Intent.OnFiltersApplied(CoachFilters(sort = SortOption.SOONEST_FREE)))
        assertEquals(ids, list.state.value.filteredCoaches.map { it.id })

        bookings.nextFree.value = mapOf(ids[1] to NextFree(2), ids[2] to NextFree(1))
        runCurrent()

        assertEquals(listOf(ids[2], ids[1], ids[0]), list.state.value.filteredCoaches.map { it.id }.take(3))
    }

    @Test
    fun aGuestIsAskedToSignInFirst() = runTest {
        val list = viewModel(UserRole.GUEST)
        advanceUntilIdle()
        val effects = mutableListOf<CoachListContract.Effect>()
        backgroundScope.launch { list.effect.collect(effects::add) }
        runCurrent()

        list.handleIntent(CoachListContract.Intent.OnSaveClicked(list.state.value.coaches.first()))
        runCurrent()

        assertEquals(CoachListContract.Effect.NavigateToWelcome, effects.last())
        assertTrue(list.state.value.savedIds.isEmpty())
    }
}
