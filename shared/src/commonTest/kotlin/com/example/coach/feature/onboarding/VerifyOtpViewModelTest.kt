package com.example.coach.feature.onboarding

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
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class VerifyOtpViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val auth = FakeAuthClient()
    private val users = FakeUserRepository()
    private val effects = mutableListOf<VerifyOtpContract.Effect>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModel(): VerifyOtpViewModel {
        val session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        session.selectRole(UserRole.COACHEE)
        val viewModel = VerifyOtpViewModel(session, auth)
        backgroundScope.launch { viewModel.effect.toList(effects) }
        runCurrent()
        return viewModel
    }

    private fun TestScope.waitForResend() {
        advanceTimeBy(30_001)
        runCurrent()
    }

    @Test
    fun resendAsksForANewCodeAndRestartsTheTimer() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnResendClick)
        runCurrent()
        assertEquals(0, auth.resendCount, "not before the timer runs out")

        waitForResend()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnResendClick)
        runCurrent()

        assertEquals(1, auth.resendCount)
        assertFalse(viewModel.state.value.isResendEnabled)
    }

    @Test
    fun failedResendSaysSoAndCanBeTriedAgain() = runTest(dispatcher) {
        val viewModel = viewModel()
        waitForResend()
        auth.failWith = "Too many requests"
        viewModel.handleIntent(VerifyOtpContract.Intent.OnResendClick)
        runCurrent()

        assertEquals("Too many requests", assertIs<VerifyOtpContract.Effect.ShowSnackbar>(effects.single()).message)
        assertTrue(viewModel.state.value.isResendEnabled)
    }

    @Test
    fun verifyingSavesTheRoleBeforeMovingOn() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("42424"))
        runCurrent()
        assertEquals(emptyList(), users.roles, "not before the last digit")

        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("424242"))
        runCurrent()

        assertEquals(listOf(UserRole.COACHEE), users.roles)
        assertTrue(viewModel.state.value.isVerified)
        assertEquals(emptyList(), effects, "stays to celebrate")

        viewModel.handleIntent(VerifyOtpContract.Intent.OnCelebrationEnd)
        runCurrent()
        assertIs<SessionState.Active>(assertIs<VerifyOtpContract.Effect.SessionResolved>(effects.single()).session)
    }

    @Test
    fun rightCodeButNoBackendLeadsToTheRetryScreen() = runTest(dispatcher) {
        users.isOffline = true
        val viewModel = viewModel()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnVerifyClick)
        runCurrent()

        assertEquals<Any>(VerifyOtpContract.Effect.SessionResolved(SessionState.Unavailable), effects.single())
    }

    @Test
    fun wrongCodeIsNotSentAgainUntilItChanges() = runTest(dispatcher) {
        val viewModel = viewModel()
        auth.failWith = "Wrong code"
        repeat(2) {
            viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("111111"))
            runCurrent()
        }
        assertEquals(1, effects.size)

        auth.failWith = null
        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("11111"))
        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("111112"))
        runCurrent()
        assertTrue(viewModel.state.value.isVerified)
    }

    @Test
    fun aResendWaitsForItsOwnTextMessage() = runTest(dispatcher) {
        val viewModel = viewModel()
        val first = viewModel.state.value.codeRequest
        waitForResend()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnResendClick)
        runCurrent()
        assertEquals(first + 1, viewModel.state.value.codeRequest)
    }

    @Test
    fun aNewCodeThatIsFasterThanTheAnswerIsKept() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("111"))
        waitForResend()
        auth.resendMillis = 1_000
        viewModel.handleIntent(VerifyOtpContract.Intent.OnResendClick)
        runCurrent()
        assertEquals("", viewModel.state.value.otpCode, "the old code no longer works")

        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("424242"))
        advanceTimeBy(1_001)
        runCurrent()

        assertEquals("424242", viewModel.state.value.otpCode)
        assertTrue(viewModel.state.value.isVerified)
    }

    @Test
    fun nothingChangesOrGoesBackOnceTheNumberIsVerified() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("424242"))
        runCurrent()

        viewModel.handleIntent(VerifyOtpContract.Intent.OnOtpChange("999999"))
        viewModel.handleIntent(VerifyOtpContract.Intent.OnBackClick)
        runCurrent()

        assertEquals("424242", viewModel.state.value.otpCode)
        assertEquals(emptyList(), effects)
    }
}
