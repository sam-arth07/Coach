package com.example.coach.navigation

import com.example.coach.core.session.SessionState
import com.example.coach.core.session.UserRole

/** The back stack to show for a session: the one place that decides where the app opens. */
fun SessionState.startStack(): List<Routes> = when (this) {
    SessionState.Restoring, SessionState.Unavailable -> listOf(Routes.Splash)
    SessionState.SignedOut -> listOf(Routes.Landing)
    SessionState.NeedsRole -> listOf(Routes.Welcome)
    is SessionState.Active -> when {
        // Welcome sits underneath so "cancel" on the selfie has somewhere to go.
        !account.isOnboarded -> listOf(Routes.Welcome, Routes.SelfieCapture)
        account.role == UserRole.COACH -> listOf(Routes.CoachHome)
        else -> listOf(Routes.CoacheeHome)
    }
}
