package com.example.coach.feature.onboarding

import com.example.coach.core.session.SessionState
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Welcome Onboarding Screen.
 */
interface WelcomeContract {
    data class State(
        val isLoading: Boolean = false,
        val error: String? = null,
        /** Swaps "Just look around first" for "Sign out": someone signed in can't browse as a guest. */
        val isSignedIn: Boolean = false,
        val isSignOutDialogOpen: Boolean = false,
        val isSigningOut: Boolean = false,
        val title: String = "How will you use COACH?",
        val subtitle: String = "You can switch later in your profile."
    )

    sealed interface Intent {
        data object OnCoachClicked : Intent
        data object OnCoacheeClicked : Intent
        data object OnGuestClicked : Intent
        data object OnSignOutClicked : Intent
        data object OnSignOutConfirmed : Intent
        data object OnSignOutDismissed : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data object NavigateToCoachRegistration : Effect
        data object NavigateToCoacheeRegistration : Effect
        data object NavigateToGuestHome : Effect

        /** Someone is already signed in, so picking a role needs no phone check. */
        data class SessionReady(val session: SessionState) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
