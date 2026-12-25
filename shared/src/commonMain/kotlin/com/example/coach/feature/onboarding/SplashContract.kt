package com.example.coach.feature.onboarding

import com.example.coach.core.session.SessionState

/**
 * MVI Contract for the launch screen, shown while the saved session is restored.
 */
interface SplashContract {
    data class State(
        val isLoading: Boolean = true,
        val error: String? = null
    )

    sealed interface Intent {
        data object OnRetryClicked : Intent
    }

    sealed interface Effect {
        /** The app knows who is using it; [session] decides the first real screen. */
        data class SessionResolved(val session: SessionState) : Effect
    }
}
