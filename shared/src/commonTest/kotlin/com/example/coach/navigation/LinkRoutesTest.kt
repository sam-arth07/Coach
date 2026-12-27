package com.example.coach.navigation

import androidx.compose.runtime.snapshots.Snapshot
import com.example.coach.core.auth.AuthState
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LinkRoutesTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val navigation = NavViewModel()

    private fun TestScope.session(auth: AuthState, isOnboarded: Boolean = true) = SessionManager(
        FakeAuthClient(auth),
        FakeUserRepository(listOf(UserRole.COACHEE), if (isOnboarded) setOf(UserRole.COACHEE) else emptySet()),
        InMemorySessionStore(),
        backgroundScope
    ).also { runCurrent() }

    private fun TestScope.show(vararg routes: Routes) {
        navigation.resetTo(routes.toList())
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun linkThatStartedTheAppWaitsForTheSplashScreen() = runTest {
        val session = session(AuthState.SignedIn("user-1", null))
        backgroundScope.launch { navigation.openSharedCoach("c1", session) }
        runCurrent()
        assertEquals(listOf<Routes>(Routes.Splash), navigation.backStack)

        show(Routes.CoacheeHome)
        assertEquals(listOf(Routes.CoacheeHome, Routes.CoachDetail("c1")), navigation.backStack)
    }

    @Test
    fun linkDoesNotSkipTheRestOfOnboarding() = runTest {
        val session = session(AuthState.SignedIn("user-1", null), isOnboarded = false)
        show(Routes.Welcome)
        navigation.openSharedCoach("c1", session)
        assertEquals(listOf<Routes>(Routes.Welcome), navigation.backStack)

        navigation.openStart(listOf(Routes.CoacheeHome))
        assertEquals(listOf(Routes.CoacheeHome, Routes.CoachDetail("c1")), navigation.backStack)
    }

    @Test
    fun someoneWithoutAnAccountSeesTheCoach() = runTest {
        val session = session(AuthState.SignedOut)
        show(Routes.Landing)
        navigation.openSharedCoach("c1", session)
        assertEquals(listOf(Routes.Landing, Routes.CoachDetail("c1")), navigation.backStack)
    }
}
