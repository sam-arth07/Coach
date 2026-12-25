package com.example.coach.feature.account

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
class DeleteAccountViewModelTest {
    private val users = FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH))
    private val effects = mutableListOf<DeleteAccountContract.Effect>()
    private lateinit var session: SessionManager

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): DeleteAccountViewModel {
        val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
        session = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)
        val viewModel = DeleteAccountViewModel(session)
        backgroundScope.launch { viewModel.effect.toList(effects) }
        runCurrent()
        users.callCount = 0
        return viewModel
    }

    @Test
    fun nothingIsDeletedBeforeItIsConfirmed() = runTest {
        val viewModel = viewModel()

        viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteClicked)
        assertEquals(true, viewModel.state.value.isConfirming)
        viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteDismissed)
        runCurrent()

        assertEquals(DeleteAccountContract.State(), viewModel.state.value)
        assertEquals(0, users.callCount)
    }

    @Test
    fun deletesOnceAndIgnoresBackMeanwhile() = runTest {
        val viewModel = viewModel()

        viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteClicked)
        repeat(2) { viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteConfirmed) }
        viewModel.handleIntent(DeleteAccountContract.Intent.OnBackClicked)
        runCurrent()

        assertEquals(1, users.callCount)
        assertEquals(emptyList(), effects)
        assertEquals(SessionState.SignedOut, session.state.value)
    }

    @Test
    fun failureIsReportedAndCanBeTriedAgain() = runTest {
        val viewModel = viewModel()
        users.isOffline = true

        viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteClicked)
        viewModel.handleIntent(DeleteAccountContract.Intent.OnDeleteConfirmed)
        runCurrent()

        assertIs<DeleteAccountContract.Effect.ShowSnackbar>(effects.single())
        assertEquals(DeleteAccountContract.State(), viewModel.state.value)
        assertIs<SessionState.Active>(session.state.value)
    }
}
