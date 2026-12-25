package com.example.coach.core.push

import com.example.coach.core.auth.AuthState
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PushUserIdTest {
    @Test
    fun saysNothingUntilItIsKnownWhoIsSignedIn() = runTest {
        val auth = FakeAuthClient(AuthState.Restoring)
        val session = SessionManager(
            auth,
            FakeUserRepository(listOf(UserRole.COACH)),
            InMemorySessionStore(),
            backgroundScope
        )
        val seen = mutableListOf<String?>()
        backgroundScope.launch { session.pushUserId().collect { seen += it } }

        runCurrent()
        auth.state.value = AuthState.Unavailable
        runCurrent()
        assertEquals(emptyList(), seen)

        auth.state.value = AuthState.SignedIn("user-1", null)
        runCurrent()
        auth.state.value = AuthState.SignedOut
        runCurrent()
        assertEquals(listOf("user-1", null), seen)
    }
}
