package com.example.coach.navigation

import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/** Shows a coach from a shared link on top of what is open, so that Back leads there again. */
suspend fun NavViewModel.openSharedCoach(coachId: String) {
    // The link may have started the app, and the splash screen replaces the whole stack.
    snapshotFlow { backStack.first() }.first { it != Routes.Splash }
    val route = Routes.CoachDetail(coachId)
    if (backStack.last() != route) navigateTo(route)
}
