package com.example.coach.core.data

import com.example.coach.core.auth.AuthState
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.booking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SavedSessionsTest {
    private val store = InMemorySessionStore()
    private val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))

    /** What a launch of the app starts with. */
    private fun TestScope.launchApp() = SavedSessions(
        AccountCache(
            store,
            SessionManager(auth, FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH)), store, backgroundScope)
        )
    ).also { runCurrent() }

    @Test
    fun keepsTheNextSessionsOfEachRole() = runTest {
        launchApp().saving(asCoach = true) { listOf(booking("b1"), booking("over", startsAt = HOUR_MS)) }
        assertEquals(listOf("b1"), launchApp().load(asCoach = true).map { it.id })
        assertEquals(emptyList(), launchApp().load(asCoach = false))
    }

    @Test
    fun forgetsThemOnSignOut() = runTest {
        launchApp().saving(asCoach = true) { listOf(booking("b1")) }
        auth.signOut()
        runCurrent()
        assertEquals(null, store.readCache("sessions.coach"))
    }

    @Test
    fun nextPersonNeverSeesThem() = runTest {
        val saved = launchApp()
        saved.saving(asCoach = true) {
            // Someone else signs in while the sessions are on their way.
            auth.state.value = AuthState.SignedIn("user-2", null)
            runCurrent()
            listOf(booking("b1"))
        }
        assertEquals(emptyList(), saved.load(asCoach = true))
    }

    @Test
    fun ignoresWhatItCannotRead() = runTest {
        store.writeCache("sessions.coach", "{\"userId\":\"user-1\",\"json\":\"{}\"}")
        assertEquals(emptyList(), launchApp().load(asCoach = true))
    }
}
