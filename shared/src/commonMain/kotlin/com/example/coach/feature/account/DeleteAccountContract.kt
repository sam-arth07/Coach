package com.example.coach.feature.account

import com.example.coach.designsystem.components.CoachSnackbarType

/** Deleting the whole account, the same for learners and coaches. */
interface DeleteAccountContract {
    data class State(
        val isConfirming: Boolean = false,
        val isDeleting: Boolean = false
    )

    sealed interface Intent {
        data object OnDeleteClicked : Intent
        data object OnDeleteConfirmed : Intent
        data object OnDeleteDismissed : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(val message: String, val type: CoachSnackbarType) : Effect
    }
}
