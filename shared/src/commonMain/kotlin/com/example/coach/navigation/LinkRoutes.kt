package com.example.coach.navigation

import androidx.compose.runtime.snapshotFlow
import com.example.coach.core.session.SessionManager
import kotlinx.coroutines.flow.first

/** Shows a coach from a shared link on top of what is open, so that Back leads there again. */
suspend fun NavViewModel.openSharedCoach(coachId: String, session: SessionManager) {
    // The link may have started the app, and the splash screen replaces the whole stack.
    snapshotFlow { backStack.first() }.first { it != Routes.Splash }
    // Opening it now would let someone skip the rest of onboarding. Guests may look around.
    if (session.account?.isOnboarded == false) {
        showAfterSignUp(coachId)
        return
    }
    val route = Routes.CoachDetail(coachId)
    if (backStack.last() != route) navigateTo(route)
}
