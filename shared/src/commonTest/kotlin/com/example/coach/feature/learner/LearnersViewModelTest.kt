package com.example.coach.feature.learner

import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.model.Learner
import com.example.coach.core.model.ListedLearner
import com.example.coach.core.network.PagedResponse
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
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class LearnersViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeLearners : LearnerRepository {
        var all = (1..50).map { ListedLearner(threadId = "t$it", name = "Learner $it") }
        var failure: Exception? = null
        val queries = mutableListOf<String>()

        override suspend fun list(query: String, offset: Int, limit: Int): PagedResponse<ListedLearner> {
            queries += query
            failure?.let { throw it }
            val found = all.filter { query in it.name }
            return PagedResponse(found.drop(offset).take(limit), found.size)
        }

        override suspend fun get(threadId: String) = Learner()

        override suspend fun saveNote(threadId: String, text: String) = Learner()

        override suspend fun setPrepaidSessions(threadId: String, sessions: Int, was: Int) = Unit
    }

    private val learners = FakeLearners()
    private val viewModel by lazy { LearnersViewModel(learners) }
    private val state get() = viewModel.state.value

    private fun TestScope.send(intent: LearnersContract.Intent) {
        viewModel.handleIntent(intent)
        advanceUntilIdle()
    }

    @Test
    fun keepsThePlaceInTheListWhenComingBack() = runTest {
        send(LearnersContract.Intent.OnShown)
        assertEquals(20, state.learners?.size)
        send(LearnersContract.Intent.OnShowMoreClicked)
        assertEquals(40, state.learners?.size)

        learners.all = learners.all.map { it.copy(note = "New") }
        send(LearnersContract.Intent.OnShown)
        assertEquals(40, state.learners?.size)
        assertTrue(state.learners.orEmpty().all { it.note == "New" })
        assertTrue(state.hasMore)
    }

    @Test
    fun searchesOnceTypingPauses() = runTest {
        send(LearnersContract.Intent.OnShown)
        assertTrue(state.canSearch)
        viewModel.handleIntent(LearnersContract.Intent.OnQueryChanged("4"))
        send(LearnersContract.Intent.OnQueryChanged("42 "))
        assertEquals(listOf("", "42"), learners.queries)
        assertEquals(listOf("t42"), state.learners?.map { it.threadId })
        assertTrue(state.canSearch)
        assertFalse(state.hasMore)
    }

    @Test
    fun aFailureOnlyShowsWhenNothingFitsTheSearch() = runTest {
        send(LearnersContract.Intent.OnShown)
        learners.failure = IllegalStateException("offline")
        send(LearnersContract.Intent.OnShown)
        assertNull(state.error)
        send(LearnersContract.Intent.OnQueryChanged("42"))
        assertEquals("offline", state.error)

        learners.failure = null
        send(LearnersContract.Intent.OnRetryClicked)
        assertNull(state.error)
        assertEquals(1, state.learners?.size)
    }

    @Test
    fun aFewNeedNoSearch() = runTest {
        learners.all = learners.all.take(5)
        send(LearnersContract.Intent.OnShown)
        assertFalse(state.canSearch)
    }

    @Test
    fun saysWhenTheyMeet() {
        val now = 1_798_275_600_000 // Sat 26 Dec 2026, 9:00 AM UTC
        val hour = 3_600_000L
        fun label(next: Long? = null, last: Long? = null) =
            ListedLearner("t", "Ravi", nextSessionAtEpochMs = next, lastSessionAtEpochMs = last).sessionLabel(now, TimeZone.UTC)

        assertEquals("Next: Tomorrow, 9:00 AM", label(next = now + 24 * hour, last = now - hour))
        assertEquals("Session happening now", label(next = now - hour / 2))
        assertEquals("Last session: Fri 25 Dec", label(last = now - 24 * hour))
        assertEquals("Nothing booked", label())
    }
}
