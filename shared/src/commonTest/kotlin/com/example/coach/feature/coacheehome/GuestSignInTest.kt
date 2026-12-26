package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockSavedCoachRepository
import com.example.coach.core.model.Progress
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.booking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GuestSignInTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun homeOpenedAsAGuestFollowsALaterSignIn() = runTest {
        val auth = FakeAuthClient()
        val users = FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE))
        val session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        session.selectRole(UserRole.GUEST)
        val home = CoacheeHomeViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            session,
            MockCoacheeProfileRepository(),
            MockQueriesRepository(),
            FakeBookings(booking("b1")).apply { progress.value = Progress(sessions = 2) },
            MockSavedCoachRepository()
        )
        runCurrent()
        assertTrue(home.state.value.isGuest)
        assertNull(home.state.value.nextSession)
        assertNull(home.state.value.progress)

        session.selectRole(UserRole.COACHEE)
        auth.verifyOtp("123456")
        runCurrent()

        assertFalse(home.state.value.isGuest)
        assertEquals("b1", home.state.value.nextSession?.id)
        assertEquals(2, home.state.value.progress?.sessions)
    }
}
