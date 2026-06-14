package com.example.coach.feature.onboarding

/**
 * MVI Contract for the Landing Screen.
 */
interface LandingContract {
    data class State(
        val isLoading: Boolean = false,
        val error: String? = null,
        val appLogoUrl: String? = null, // In case we want to dynamic load logo
        val title: String = "Learn Anything. Anywhere.",
        val subtitle: String = "At your doorstep."
    )

    sealed interface Intent {
        data object GetStartedClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data object NavigateToOnboarding : Effect
    }
}
