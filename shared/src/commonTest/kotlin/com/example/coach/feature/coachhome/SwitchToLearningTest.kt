package com.example.coach.feature.coachhome

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockUserRepository
import com.example.coach.core.session.Account
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.navigation.Routes
import com.example.coach.navigation.startStack
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SwitchToLearningTest {
    private val dispatcher = StandardTestDispatcher()
    private val users = FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH))
    private val effects = mutableListOf<CoachProfileContract.Effect>()
    private val switches = mutableListOf<Account>()
    private lateinit var session: SessionManager

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.switch(): CoachProfileViewModel {
        val auth = FakeAuthClient(AuthState.SignedIn("user-1", "+911111111111"))
        session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        val profiles = MockCoachProfileRepository()
        val viewModel = CoachProfileViewModel(profiles, MockCoachRepository(profiles), MockUserRepository(), session)
        backgroundScope.launch { viewModel.effect.toList(effects) }
        backgroundScope.launch { session.roleSwitches.toList(switches) }
        runCurrent()
        return viewModel
    }

    @Test
    fun aCoachCanAlsoLearnAndIsAskedForTheMissingPhoto() = runTest(dispatcher) {
        switch().handleIntent(CoachProfileContract.Intent.OnSwitchToLearningClicked)
        runCurrent()

        assertEquals(listOf(UserRole.COACH, UserRole.COACHEE), users.roles)
        assertEquals(UserRole.COACHEE, switches.single().role)
        assertEquals(listOf(Routes.Welcome, Routes.SelfieCapture), session.state.value.startStack())
    }

    @Test
    fun failedSwitchStaysACoach() = runTest(dispatcher) {
        val viewModel = switch()
        users.isOffline = true
        viewModel.handleIntent(CoachProfileContract.Intent.OnSwitchToLearningClicked)
        runCurrent()

        assertIs<CoachProfileContract.Effect.ShowSnackbar>(effects.single())
        assertEquals(emptyList(), switches)
        assertEquals(UserRole.COACH, session.activeRole)
        assertFalse(viewModel.state.value.isSwitchingRole)
    }
}
