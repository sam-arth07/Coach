package com.example.coach.feature.onboarding

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.CoacheeProfile
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.onboarding.YourNameContract.Effect
import com.example.coach.feature.onboarding.YourNameContract.Intent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class YourNameViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val coaches = MockCoachProfileRepository()
    private val coachees = MockCoacheeProfileRepository()
    private val effects = mutableListOf<Effect>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModel(role: UserRole): YourNameViewModel {
        val auth = FakeAuthClient()
        val session = SessionManager(auth, FakeUserRepository(), InMemorySessionStore(), backgroundScope)
        session.selectRole(role)
        auth.verifyOtp("424242")
        session.awaitSignedIn()
        val viewModel = YourNameViewModel(session, coaches, coachees)
        backgroundScope.launch { viewModel.effect.toList(effects) }
        advanceTimeBy(1_000)
        return viewModel
    }

    private fun TestScope.send(viewModel: YourNameViewModel, vararg intents: Intent) = intents.forEach {
        viewModel.handleIntent(it)
        advanceTimeBy(5_000)
    }

    @Test
    fun aNewCoachIsNotCalledCoach() = runTest(dispatcher) {
        coaches.update(CoachProfile(bio = "Hi"))
        val viewModel = viewModel(UserRole.COACH)
        assertEquals("", viewModel.state.value.name)

        send(viewModel, Intent.OnNameChanged("  "), Intent.OnContinueClicked)
        assertFalse(viewModel.state.value.canContinue)
        assertEquals(emptyList(), effects)

        send(viewModel, Intent.OnNameChanged(" Asha Rao "), Intent.OnContinueClicked)
        assertEquals(CoachProfile(name = "Asha Rao", bio = "Hi"), coaches.profile.value)
        assertEquals<List<Effect>>(listOf(Effect.NavigateToPhoto), effects)
    }

    @Test
    fun aNameGivenEarlierIsFilledIn() = runTest(dispatcher) {
        coachees.update(CoacheeProfile(name = "Meera", goal = "Run 5 km"))
        val viewModel = viewModel(UserRole.COACHEE)
        assertEquals("Meera", viewModel.state.value.name)

        send(viewModel, Intent.OnContinueClicked)
        assertEquals(CoacheeProfile(name = "Meera", goal = "Run 5 km"), coachees.profile.value)
        assertEquals<List<Effect>>(listOf(Effect.NavigateToPhoto), effects)
    }
}
