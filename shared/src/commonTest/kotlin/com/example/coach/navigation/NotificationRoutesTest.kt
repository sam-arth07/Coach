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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationRoutesTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))
    private val users = FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE, UserRole.COACH))
    private val navigation = NavViewModel()

    private fun TestScope.session() = SessionManager(auth, users, InMemorySessionStore(), backgroundScope)

    private fun message(role: String = "COACHEE") = mapOf("type" to "message", "threadId" to "t1", "role" to role)

    private fun TestScope.show(vararg routes: Routes) {
        navigation.resetTo(routes.toList())
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun tapThatStartedTheAppOpensTheChatOnTopOfHome() = runTest {
        auth.state.value = AuthState.Restoring
        val session = session()
        backgroundScope.launch { navigation.openNotification(message(), session) }
        runCurrent()
        assertEquals(listOf<Routes>(Routes.Splash), navigation.backStack)

        auth.state.value = AuthState.SignedIn("user-1", null)
        runCurrent()
        // The splash screen moves on by itself, and must not take the chat with it.
        assertEquals(listOf<Routes>(Routes.Splash), navigation.backStack)
        show(Routes.CoacheeHome)

        assertEquals(listOf(Routes.CoacheeHome, Routes.Queries("t1")), navigation.backStack)
    }

    @Test
    fun openInboxIsAskedForTheChatInstead() = runTest {
        val session = session()
        show(Routes.CoacheeHome, Routes.Queries())
        navigation.openNotification(message(), session)

        assertEquals(listOf(Routes.CoacheeHome, Routes.Queries()), navigation.backStack)
        assertEquals("t1", navigation.chatRequests.first())
    }

    @Test
    fun reminderOpensItsSessionOnce() = runTest {
        val session = session()
        val reminder = mapOf("type" to "session", "bookingId" to "b1", "role" to "COACHEE")
        show(Routes.CoacheeHome, Routes.Queries())
        assertTrue(navigation.isWorthShowing(reminder, UserRole.COACHEE))
        repeat(2) { navigation.openNotification(reminder, session) }

        assertEquals(listOf(Routes.CoacheeHome, Routes.Queries(), Routes.SessionDetail("b1")), navigation.backStack)
    }

    @Test
    fun practiceOpensTheTasksOfItsConversation() = runTest {
        val session = session()
        show(Routes.CoacheeHome)
        navigation.openNotification(mapOf("type" to "practice", "threadId" to "t1", "role" to "COACHEE"), session)
        assertEquals(listOf(Routes.CoacheeHome, Routes.Practice("t1")), navigation.backStack)
    }

    @Test
    fun anAnsweredReviewOpensTheCoachOrRefreshesTheirOpenPage() = runTest {
        val session = session()
        val answer = mapOf("type" to "reviewAnswer", "coachId" to "c1", "role" to "COACHEE")
        show(Routes.CoacheeHome)
        navigation.openNotification(answer, session)
        assertEquals(0, navigation.refreshes)

        navigation.openNotification(answer, session)
        assertEquals(listOf(Routes.CoacheeHome, Routes.CoachDetail("c1")), navigation.backStack)
        assertEquals(1, navigation.refreshes)
    }

    @Test
    fun messageForTheOtherRoleSwitchesToItFirst() = runTest {
        users.roles = listOf(UserRole.COACHEE, UserRole.COACH)
        val session = session()
        session.selectRole(UserRole.COACHEE)
        show(Routes.CoacheeHome)
        backgroundScope.launch { navigation.openNotification(message("COACH"), session) }
        runCurrent()
        assertEquals(UserRole.COACH, session.activeRole)
        assertEquals(listOf<Routes>(Routes.CoacheeHome), navigation.backStack)

        show(Routes.CoachHome)
        assertEquals(listOf(Routes.CoachHome, Routes.Queries("t1")), navigation.backStack)
    }

    @Test
    fun tapNeverAddsARoleToTheAccount() = runTest {
        val session = session()
        show(Routes.CoacheeHome)
        navigation.openNotification(message("COACH"), session)

        assertEquals(listOf(UserRole.COACHEE), users.roles)
        assertEquals(UserRole.COACHEE, session.activeRole)
        assertEquals(listOf<Routes>(Routes.CoacheeHome), navigation.backStack)
    }

    @Test
    fun nothingOpensForSomeoneSignedOutOrForUnknownData() = runTest {
        auth.state.value = AuthState.SignedOut
        val session = session()
        show(Routes.Landing)
        navigation.openNotification(message(), session)
        navigation.openNotification(mapOf("type" to "offer"), session)
        navigation.openNotification(mapOf("type" to "session", "role" to "COACHEE"), session)
        navigation.openNotification(message("ADMIN"), session)

        assertEquals(listOf<Routes>(Routes.Landing), navigation.backStack)
    }

    @Test
    fun tapForTheOtherRoleDoesNotCloseAForm() = runTest {
        users.roles = listOf(UserRole.COACHEE, UserRole.COACH)
        val session = session()
        session.selectRole(UserRole.COACHEE)
        show(Routes.CoacheeHome, Routes.CoacheeProfile)
        navigation.hasUnsavedChanges = true
        navigation.openNotification(message("COACH"), session)

        assertEquals(UserRole.COACHEE, session.activeRole)
        assertEquals(listOf(Routes.CoacheeHome, Routes.CoacheeProfile), navigation.backStack)
    }

    @Test
    fun bookedSessionLetsATapForTheOtherRoleThrough() = runTest {
        users.roles = listOf(UserRole.COACHEE, UserRole.COACH)
        val session = session()
        session.selectRole(UserRole.COACHEE)
        show(Routes.CoacheeHome, Routes.BookSession("c1"))
        navigation.openNotification(message("COACH"), session)
        assertEquals(UserRole.COACHEE, session.activeRole)

        navigation.isFormSent = true
        backgroundScope.launch { navigation.openNotification(message("COACH"), session) }
        runCurrent()
        assertEquals(UserRole.COACH, session.activeRole)
    }

    @Test
    fun profileWithoutChangesLetsATapForTheOtherRoleThrough() = runTest {
        users.roles = listOf(UserRole.COACHEE, UserRole.COACH)
        val session = session()
        session.selectRole(UserRole.COACHEE)
        show(Routes.CoacheeHome, Routes.CoacheeProfile)
        backgroundScope.launch { navigation.openNotification(message("COACH"), session) }
        runCurrent()

        assertEquals(UserRole.COACH, session.activeRole)
    }

    @Test
    fun onlyAScreenThatShowsTheMessageKeepsItFromPoppingUp() = runTest {
        show(Routes.CoacheeHome)
        assertTrue(navigation.isWorthShowing(message(), UserRole.COACHEE))

        show(Routes.CoacheeHome, Routes.Queries())
        assertFalse(navigation.isWorthShowing(message(), UserRole.COACHEE))
        assertTrue(navigation.isWorthShowing(message("COACH"), UserRole.COACHEE))

        navigation.openThreadId = "t1"
        assertFalse(navigation.isWorthShowing(message(), UserRole.COACHEE))
        navigation.openThreadId = "t2"
        assertTrue(navigation.isWorthShowing(message(), UserRole.COACHEE))
    }
}
