package com.example.coach.feature.coachhome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.ThreadStats
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoachStatsTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeQueries : QueriesRepository by MockQueriesRepository() {
        val inbox = MutableStateFlow<Inbox>(Inbox.Loading)
        var stats: ThreadStats? = null

        override fun inbox(asCoach: Boolean) = inbox
        override suspend fun coachStats() = stats ?: error("offline")
    }

    @Test
    fun numbersAppearOnceTheyLoadAndFollowTheInbox() = runTest {
        val queries = FakeQueries()
        val home = CoachHomeViewModel(MockCoachProfileRepository(), queries)
        runCurrent()
        queries.inbox.value = Inbox.Loaded(emptyList())
        runCurrent()
        assertNull(home.state.value.stats)

        queries.stats = ThreadStats(total = 2, unread = 1, replyRatePercent = 50)
        advanceTimeBy(11_000)
        assertEquals(queries.stats, home.state.value.stats)

        queries.stats = ThreadStats(total = 2, unread = 0, replyRatePercent = 100)
        queries.inbox.value = Inbox.Loading
        runCurrent()
        assertEquals(50, home.state.value.stats?.replyRatePercent)
        queries.inbox.value = Inbox.Loaded(emptyList())
        runCurrent()
        assertEquals(100, home.state.value.stats?.replyRatePercent)
    }
}
