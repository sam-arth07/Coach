package com.example.coach.navigation

import androidx.compose.runtime.snapshotFlow
import com.example.coach.core.session.Account
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Whether a notification with this data should pop up now. The inbox refreshes by
 * itself, but only with the messages of the current [role], and an open chat covers
 * the others.
 */
fun NavViewModel.isWorthShowing(data: Map<String, String>, role: UserRole?): Boolean {
    val isInInbox = data["type"] == "message" && data["role"] == role?.name && backStack.last() is Routes.Queries
    return !isInInbox || (openThreadId != null && openThreadId != data["threadId"])
}

/**
 * Shows what a tapped notification is about. The backend's `internal/notification`
 * decides what is in [data].
 */
suspend fun NavViewModel.openNotification(data: Map<String, String>, session: SessionManager) {
    val screen = screenFor(data)
    val role = UserRole.entries.find { it.name == data["role"] }
    if (screen == null || role == null) return
    val account = session.useAs(role, canSwitch = !holdsEdits())?.takeIf { it.isOnboarded } ?: return

    // Starting up and switching role both reset the back stack to this home,
    // which would drop a screen opened before that.
    val home = SessionState.Active(account).startStack().first()
    withTimeoutOrNull(10.seconds) {
        snapshotFlow { backStack.first() }.first { it == home }
        val current = backStack.last()
        when {
            // An open inbox stays, because that chat may be open in it with a reply half written.
            screen is Routes.Queries && current is Routes.Queries -> screen.threadId?.let(::requestChat)
            screen != current -> navigateTo(screen)
            else -> refreshCurrent()
        }
    }
}

private fun screenFor(data: Map<String, String>): Routes? = when (data["type"]) {
    "message" -> data["threadId"]?.let { Routes.Queries(it) }
    // A reminder that a session starts soon, or the coach's summary of one.
    "session" -> data["bookingId"]?.let { Routes.SessionDetail(it) }
    // The coach gave the learner something to do, or the learner did all of it.
    "practice" -> data["threadId"]?.let { Routes.Practice(it) }
    // A learner rated the coach.
    "review" -> Routes.MyReviews
    // The coach answered the learner's review, which their page shows.
    "reviewAnswer" -> data["coachId"]?.let { Routes.CoachDetail(it) }
    // A coach the learner waits for can be booked again.
    "freeTime" -> data["coachId"]?.let { Routes.CoachDetail(it) }
    else -> null
}

/**
 * Changing role closes every screen, and these forms would lose what was typed or picked. A
 * chat or a session isn't one: people leave those open, and a tap should still work.
 */
private fun NavViewModel.holdsEdits(): Boolean = hasUnsavedChanges ||
    backStack.dropLast(if (isFormSent) 1 else 0).any { it.canHoldEdits() } ||
    // The changes of these are in hasUnsavedChanges only while nothing covers them.
    backStack.dropLast(1).any { it == Routes.CoacheeProfile || it == Routes.MyReviews || it is Routes.Practice }

private fun Routes.canHoldEdits() = this is Routes.EditCoachProfile || this is Routes.SendInterest ||
    this is Routes.BookSession || this is Routes.MoveSession || this is Routes.SuggestTime ||
    this is Routes.SessionHours || this is Routes.Learner || this is Routes.SessionSummary

/**
 * The signed-in account in [role], switching to it if needed: one person can be a
 * coach in one conversation and a learner in another. Null if nobody is signed in,
 * the account doesn't have the role, or the switch failed or has to wait.
 */
private suspend fun SessionManager.useAs(role: UserRole, canSwitch: Boolean): Account? {
    // The tap may have started the app, which first restores the session.
    state.first { it != SessionState.Restoring && it != SessionState.Unavailable }
    if (account == null || account?.role == role) return account
    if (!canSwitch) {
        val side = if (role == UserRole.COACH) "coaching" else "learning"
        CoachSnackbarManager.show("That is on your $side side. Finish here first, then switch to it")
    } else {
        try {
            // The data of a tap can't be trusted: other Android apps can make one up.
            switchToExistingRole(role)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CoachSnackbarManager.show(e.message ?: "Couldn't open the notification", CoachSnackbarType.Error)
        }
    }
    return account?.takeIf { it.role == role }
}
