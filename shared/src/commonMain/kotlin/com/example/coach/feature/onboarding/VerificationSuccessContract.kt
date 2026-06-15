package com.example.coach.feature.onboarding

/**
 * MVI Contract for the Verification Success Screen.
 */
interface VerificationSuccessContract {
    data class State(
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        data object OnContinueClick : Intent
    }

    sealed interface Effect {
        data object NavigateToDashboard : Effect
    }
}
