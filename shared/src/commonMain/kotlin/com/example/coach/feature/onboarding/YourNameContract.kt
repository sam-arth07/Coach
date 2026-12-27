package com.example.coach.feature.onboarding

import com.example.coach.designsystem.components.CoachSnackbarType

/** The step that asks a new person for their name, which is what the other side sees. */
interface YourNameContract {
    data class State(
        val name: String = "",
        val isCoach: Boolean = false,
        val isSaving: Boolean = false
    ) {
        val canContinue: Boolean get() = name.isNotBlank() && !isSaving
    }

    sealed interface Intent {
        data class OnNameChanged(val name: String) : Intent
        data object OnContinueClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateToPhoto : Effect
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}

const val MAX_NAME_LENGTH = 60
