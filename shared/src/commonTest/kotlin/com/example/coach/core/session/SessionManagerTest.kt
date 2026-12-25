package com.example.coach.core.session

import com.example.coach.core.auth.AuthException
import com.example.coach.core.auth.AuthState
import com.example.coach.core.network.ApiException
import com.example.coach.navigation.Routes
import com.example.coach.navigation.startStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {
    private val signedIn = AuthState.SignedIn("user-1", "+911111111111")
    private val auth = FakeAuthClient(AuthState.Restoring)
    private val users = FakeUserRepository()
    private val store = InMemorySessionStore()
    private val signOuts = mutableListOf<SignOutReason>()

    private fun TestScope.manager(): SessionManager {
        val manager = SessionManager(auth, users, store, backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { manager.signOuts.toList(signOuts) }
        runCurrent()
        return manager
    }

    @Test
    fun returningUserGoesStraightHomeWithoutAskingTheBackend() = runTest {
        store.save(SessionRecord("user-1", UserRole.COACH, isOnboarded = true))
        val session = manager()
        assertEquals(listOf<Routes>(Routes.Splash), session.state.value.startStack())

        auth.state.value = signedIn
        runCurrent()

        assertEquals(listOf<Routes>(Routes.CoachHome), session.state.value.startStack())
        assertEquals("+911111111111", session.account?.phoneNumber)
        assertEquals(0, users.callCount)
    }

    @Test
    fun beingOfflineAtLaunchIsNotTreatedAsSignedOut() = runTest {
        val record = SessionRecord("user-1", UserRole.COACHEE, isOnboarded = true)
        store.save(record)
        val session = manager()

        auth.state.value = AuthState.Unavailable
        runCurrent()
        assertEquals(SessionState.Unavailable, session.state.value)
        assertEquals(record, store.load())

        auth.stateAfterRetry = signedIn
        session.retry()
        runCurrent()
        assertEquals(listOf<Routes>(Routes.CoacheeHome), session.state.value.startStack())
        assertEquals(emptyList(), signOuts)
    }

    @Test
    fun retryThatFailsAgainShowsTheErrorAgain() = runTest {
        val session = manager()
        auth.state.value = AuthState.Unavailable
        runCurrent()

        session.retry()
        runCurrent()

        assertEquals(SessionState.Unavailable, session.state.value)
    }

    @Test
    fun newAccountGetsTheChosenRoleAndGoesToTheSelfie() = runTest {
        auth.state.value = AuthState.SignedOut
        val session = manager()
        session.selectRole(UserRole.COACH)
        assertEquals(UserRole.COACH, session.activeRole)

        auth.state.value = signedIn
        runCurrent()

        assertEquals(listOf(UserRole.COACH), users.roles)
        assertEquals(listOf<Routes>(Routes.Welcome, Routes.SelfieCapture), session.state.value.startStack())

        session.completeOnboarding()
        assertEquals(listOf<Routes>(Routes.CoachHome), session.state.value.startStack())
        assertEquals(SessionRecord("user-1", UserRole.COACH, isOnboarded = true), store.load())
    }

    @Test
    fun signingInOnANewPhoneSkipsTheSelfieIfTheProfileHasOne() = runTest {
        users.roles = listOf(UserRole.COACHEE)
        users.rolesWithPhoto = setOf(UserRole.COACHEE)
        auth.state.value = signedIn
        val session = manager()

        assertEquals(listOf<Routes>(Routes.CoacheeHome), session.state.value.startStack())
    }

    @Test
    fun accountWithBothRolesPicksOneWithoutAPhoneCheck() = runTest {
        users.roles = listOf(UserRole.COACH, UserRole.COACHEE)
        users.rolesWithPhoto = setOf(UserRole.COACH, UserRole.COACHEE)
        auth.state.value = signedIn
        val session = manager()
        assertEquals(listOf<Routes>(Routes.Welcome), session.state.value.startStack())

        session.selectRole(UserRole.COACH)

        assertEquals(listOf<Routes>(Routes.CoachHome), session.state.value.startStack())
    }

    @Test
    fun failedAccountLookupCanBeRetried() = runTest {
        users.roles = listOf(UserRole.COACH)
        users.isOffline = true
        auth.state.value = signedIn
        val session = manager()
        assertEquals(SessionState.Unavailable, session.state.value)

        users.isOffline = false
        session.retry()
        runCurrent()
        assertEquals(UserRole.COACH, session.account?.role)
    }

    @Test
    fun backgroundRefreshFailureKeepsTheSession() = runTest {
        store.save(SessionRecord("user-1", UserRole.COACH, isOnboarded = true))
        auth.state.value = signedIn
        val session = manager()

        auth.state.value = AuthState.Unavailable
        runCurrent()
        auth.state.value = AuthState.Restoring
        runCurrent()

        assertEquals(UserRole.COACH, session.account?.role)
        assertEquals(emptyList(), signOuts)
    }

    @Test
    fun signingOutForgetsTheAccount() = runTest {
        store.save(SessionRecord("user-1", UserRole.COACH, isOnboarded = true))
        auth.state.value = signedIn
        val session = manager()

        session.signOut()
        runCurrent()

        assertEquals(SessionState.SignedOut, session.state.value)
        assertNull(session.activeRole)
        assertNull(store.load())
        assertEquals(listOf(SignOutReason.Requested), signOuts)
    }

    private fun TestScope.signedInManager(): SessionManager {
        store.save(SessionRecord("user-1", UserRole.COACH, isOnboarded = true))
        auth.state.value = signedIn
        return manager()
    }

    @Test
    fun deletingTheAccountEndsTheSessionAndSaysWhy() = runTest {
        val session = signedInManager()

        session.deleteAccount()
        runCurrent()

        assertEquals(SessionState.SignedOut, session.state.value)
        assertEquals(listOf(SignOutReason.AccountDeleted), signOuts)
        assertNull(store.load())
    }

    @Test
    fun failedDeletionKeepsTheSession() = runTest {
        val session = signedInManager()
        val expired = ApiException("session is missing or expired", "UNAUTHORIZED", 401)

        for (failure in listOf(Exception("offline"), expired)) {
            users.deletionFailure = failure
            assertFailsWith<Exception> { session.deleteAccount() }
            runCurrent()
            assertEquals(UserRole.COACH, session.account?.role)
        }

        auth.state.value = AuthState.SignedOut
        runCurrent()
        assertEquals(listOf(SignOutReason.Expired), signOuts)
    }

    @Test
    fun deletionWhoseAnswerGotLostIsFinishedByTryingAgain() = runTest {
        val session = signedInManager()

        users.deletionFailure = ApiException("this account was deleted", "ACCOUNT_DELETED", 401)
        session.deleteAccount()
        runCurrent()

        assertEquals(listOf(SignOutReason.AccountDeleted), signOuts)
    }

    @Test
    fun failedSignOutKeepsTheSessionAndALaterExpiryIsReportedAsOne() = runTest {
        store.save(SessionRecord("user-1", UserRole.COACH, isOnboarded = true))
        auth.state.value = signedIn
        val session = manager()

        auth.failWith = "nope"
        assertFailsWith<AuthException> { session.signOut() }
        assertEquals(UserRole.COACH, session.account?.role)

        auth.state.value = AuthState.SignedOut
        runCurrent()
        assertEquals(listOf(SignOutReason.Expired), signOuts)
    }

    @Test
    fun neverHavingSignedInIsNotReportedAsASignOut() = runTest {
        auth.state.value = AuthState.SignedOut
        val session = manager()
        assertEquals(listOf<Routes>(Routes.Landing), session.state.value.startStack())
        assertEquals(emptyList(), signOuts)
    }

    @Test
    fun accountDataIsDroppedWhenThePersonChanges() = runTest {
        users.roles = listOf(UserRole.COACH)
        auth.state.value = signedIn
        val session = manager()
        val profile = AccountScoped(session, UserRole.COACH, "", backgroundScope) {
            "profile of ${session.account?.userId}"
        }
        profile.awaitLoaded()
        assertEquals("profile of user-1", profile.value.value)

        session.signOut()
        runCurrent()
        assertEquals("", profile.value.value)

        auth.state.value = AuthState.SignedIn("user-2", null)
        runCurrent()
        profile.awaitLoaded()
        assertEquals("profile of user-2", profile.value.value)
    }
}
