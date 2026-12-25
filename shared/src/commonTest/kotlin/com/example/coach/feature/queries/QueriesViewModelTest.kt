package com.example.coach.feature.queries

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class QueriesViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeQueries : QueriesRepository by MockQueriesRepository() {
        val chats = mutableMapOf<String, MutableStateFlow<List<QueryMessage>>>()
        var isOffline = false
        val sending = CompletableDeferred<QueryMessage>()

        fun chat(threadId: String) = chats.getOrPut(threadId) { MutableStateFlow(emptyList()) }

        override fun messages(threadId: String): Flow<List<QueryMessage>> = flow {
            if (isOffline) error("offline")
            emitAll(chat(threadId))
        }

        override suspend fun sendMessage(threadId: String, text: String, senderIsCoach: Boolean) = sending.await()
    }

    private val queries = FakeQueries()

    private fun TestScope.viewModel(): QueriesViewModel {
        val session = SessionManager(
            FakeAuthClient(AuthState.SignedIn("user-1", null)),
            FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE)),
            InMemorySessionStore(),
            backgroundScope
        )
        runCurrent()
        return QueriesViewModel(queries, MockReviewRepository(), session)
    }

    private fun thread(id: String) = QueryThread(id, "c1", "Asha", "Ravi", "", 0)

    private fun message(id: String, threadId: String = "t1") = QueryMessage(id, threadId, false, "text of $id", 0)

    private fun QueriesViewModel.shownIds() = state.value.messages.map { it.id }

    @Test
    fun replyThatCrossedWithASentMessageGoesAboveIt() = runTest {
        val viewModel = viewModel()
        queries.chat("t1").value = listOf(message("m1"))
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()

        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello and more"))
        queries.sending.complete(message("m3"))
        runCurrent()
        assertEquals(listOf("m1", "m3"), viewModel.shownIds())
        assertEquals("and more", viewModel.state.value.draftMessage)

        queries.chat("t1").value = listOf(message("m1"), message("m2"), message("m3"))
        runCurrent()
        assertEquals(listOf("m1", "m2", "m3"), viewModel.shownIds())
    }

    @Test
    fun messageSentFromAClosedChatDoesNotLandInTheNextOne() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()

        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t2")))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("for t2"))
        queries.sending.complete(message("m1"))
        runCurrent()

        assertEquals(emptyList(), viewModel.shownIds())
        assertEquals("for t2", viewModel.state.value.draftMessage)
        assertFalse(viewModel.state.value.isSending)
    }

    @Test
    fun closedChatStopsFollowingItsThread() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()
        assertEquals(1, queries.chat("t1").subscriptionCount.value)

        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        runCurrent()

        assertEquals(0, queries.chat("t1").subscriptionCount.value)
        assertNull(viewModel.state.value.selectedThread)
    }

    @Test
    fun chatThatFailedToLoadSaysSoOnceAndThenRecovers() = runTest {
        val viewModel = viewModel()
        val effects = mutableListOf<QueriesContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        queries.isOffline = true
        queries.chat("t1").value = listOf(message("m1"))
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        advanceTimeBy(12_000)
        assertTrue(viewModel.state.value.isChatLoading)
        assertEquals(1, effects.size)

        queries.isOffline = false
        advanceTimeBy(6_000)

        assertEquals(listOf("m1"), viewModel.shownIds())
        assertFalse(viewModel.state.value.isChatLoading)
    }
}
