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
 * Whether a notification with this data should pop up over [route]. The inbox and
 * its chats refresh by themselves, but only with the messages of the current [role].
 */
fun Map<String, String>.isWorthShowingOver(route: Routes, role: UserRole?): Boolean =
    this["type"] != "message" || route !is Routes.Queries || this["role"] != role?.name

/**
 * Shows what a tapped notification is about. The backend's `internal/notification`
 * decides what is in [data].
 */
suspend fun NavViewModel.openNotification(data: Map<String, String>, session: SessionManager) {
    val threadId = data["threadId"]
    val role = UserRole.entries.find { it.name == data["role"] }
    if (data["type"] != "message" || threadId == null || role == null) return
    val account = session.useAs(role)?.takeIf { it.isOnboarded } ?: return

    // Starting up and switching role both reset the back stack to this home,
    // which would drop a screen opened before that.
    val home = SessionState.Active(account).startStack().first()
    withTimeoutOrNull(10.seconds) {
        snapshotFlow { backStack.first() }.first { it == home }
        // An open inbox stays, because that chat may be open in it with a reply half written.
        if (backStack.last() is Routes.Queries) requestChat(threadId) else navigateTo(Routes.Queries(threadId))
    }
}

/**
 * The signed-in account in [role], switching to it if needed: one person can be a
 * coach in one conversation and a learner in another. Null if nobody is signed in,
 * the account doesn't have the role, or the switch failed.
 */
private suspend fun SessionManager.useAs(role: UserRole): Account? {
    // The tap may have started the app, which first restores the session.
    state.first { it != SessionState.Restoring && it != SessionState.Unavailable }
    if (account != null && account?.role != role) {
        try {
            // The data of a tap can't be trusted: other Android apps can make one up.
            switchToExistingRole(role)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CoachSnackbarManager.show(e.message ?: "Couldn't open the conversation", CoachSnackbarType.Error)
        }
    }
    return account?.takeIf { it.role == role }
}
