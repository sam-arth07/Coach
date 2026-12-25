package com.example.coach.core.session

import com.example.coach.core.auth.AuthState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountScopedTest {
    private val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
    private val users = FakeUserRepository(roles = listOf(UserRole.COACH))
    private var isOffline = false
    private var fetchCount = 0

    private fun TestScope.signedInSession(): SessionManager =
        SessionManager(auth, users, InMemorySessionStore(), backgroundScope).also { runCurrent() }

    private fun TestScope.profile(session: SessionManager = signedInSession()) =
        AccountScoped(session, UserRole.COACH, "", backgroundScope) {
            fetchCount++
            if (isOffline) error("offline")
            "profile of ${session.account?.userId}"
        }.also { runCurrent() }

    @Test
    fun failedFetchIsReportedAndTriedAgain() = runTest {
        isOffline = true
        val profile = profile()
        assertFailsWith<AccountDataException> { profile.awaitLoaded() }

        isOffline = false
        profile.awaitLoaded()

        assertEquals("profile of user-1", profile.value.value)
    }

    @Test
    fun nothingIsSavedOverAProfileThatNeverLoaded() = runTest {
        isOffline = true
        val profile = profile()
        var saved = false

        assertFailsWith<AccountDataException> {
            profile.update {
                saved = true
                "blank"
            }
        }
        assertFalse(saved)

        isOffline = false
        profile.awaitLoaded()
        profile.update { "edited" }
        assertEquals("edited", profile.value.value)
    }

    @Test
    fun callersShareOneFetchAndLaterOnesNeedNone() = runTest {
        val profile = profile()
        profile.awaitLoaded()
        profile.awaitLoaded()
        assertEquals(1, fetchCount)
    }

    @Test
    fun aFetchThatOutlivesItsPersonIsNotShownToTheNext() = runTest {
        val session = signedInSession()
        val slowFetch = CompletableDeferred<String>()
        var isFirstFetch = true
        isOffline = true
        val profile = AccountScoped(session, UserRole.COACH, "", backgroundScope) {
            when {
                isOffline -> error("offline")
                isFirstFetch -> {
                    isFirstFetch = false
                    slowFetch.await()
                }
                else -> "profile of ${session.account?.userId}"
            }
        }
        runCurrent()
        isOffline = false
        val waiting = async { profile.awaitLoaded() }
        runCurrent()

        session.signOut()
        auth.state.value = AuthState.SignedIn("user-2", null)
        runCurrent()
        slowFetch.complete("profile of user-1")
        waiting.await()
        runCurrent()

        assertEquals("profile of user-2", profile.value.value)
    }
}
