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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class UnreadDotTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun dotIsOnlyThereWhileAThreadIsUnread() = runTest {
        val queries = MockQueriesRepository()
        val home = CoacheeHomeViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            SessionManager(FakeAuthClient(), FakeUserRepository(), InMemorySessionStore(), backgroundScope),
            MockCoacheeProfileRepository(),
            MockProfileImageRepository(),
            queries
        )
        assertFalse(home.state.value.unreadQueries)
        runCurrent()
        assertTrue(home.state.value.unreadQueries)

        queries.threads(asCoach = false).value.filter { it.unread }.forEach { queries.messages(it.id).first() }
        runCurrent()

        assertFalse(home.state.value.unreadQueries)
    }
}
