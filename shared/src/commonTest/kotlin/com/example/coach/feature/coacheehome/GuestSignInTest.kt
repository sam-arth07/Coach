package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.MockProfileImageRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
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
            MockProfileImageRepository(),
            MockQueriesRepository()
        )
        runCurrent()
        assertTrue(home.state.value.isGuest)

        session.selectRole(UserRole.COACHEE)
        auth.verifyOtp("123456")
        runCurrent()

        assertFalse(home.state.value.isGuest)
    }
}
