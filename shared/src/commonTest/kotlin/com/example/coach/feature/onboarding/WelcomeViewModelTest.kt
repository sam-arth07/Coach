package com.example.coach.feature.onboarding

import com.example.coach.core.auth.AuthState
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
class WelcomeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun someoneWithoutASelfieCanSignOutInsteadOfBrowsingAsAGuest() = runTest {
        val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
        val users = FakeUserRepository(roles = listOf(UserRole.COACH))
        val session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        val viewModel = WelcomeViewModel(session)
        runCurrent()
        assertTrue(viewModel.state.value.isSignedIn)

        viewModel.handleIntent(WelcomeContract.Intent.OnSignOutConfirmed)
        runCurrent()

        assertEquals(SessionState.SignedOut, session.state.value)
        assertFalse(viewModel.state.value.isSignedIn)
    }
}
