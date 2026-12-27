package com.example.coach.core.data

import com.example.coach.core.auth.AuthState
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatDraftsTest {
    private val store = InMemorySessionStore()
    private var now = Instant.fromEpochMilliseconds(1_798_425_000_000L)
    private val clock = object : Clock {
        override fun now() = now
    }

    /** What a launch of the app starts with. */
    private fun TestScope.launchApp(): ChatDrafts {
        val session = SessionManager(
            FakeAuthClient(AuthState.SignedIn("user-1", null)),
            FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE)),
            store,
            backgroundScope
        )
        runCurrent()
        return ChatDrafts(AccountCache(store, session), clock)
    }

    @Test
    fun theSameWordsDaysLaterAreANewMessage() = runTest {
        val first = launchApp().startSending("t1", "I'm late")
        now += 10.minutes
        assertEquals(first, launchApp().startSending("t1", "I'm late"))
        now += 6.hours
        assertNotEquals(first, launchApp().startSending("t1", "I'm late"))
    }
}
