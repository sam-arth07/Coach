package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachSnackbarType

/** The coach writes what a session was about, for the learner to come back to. */
interface SessionSummaryContract {
    data class State(
        val booking: Booking? = null,
        val summary: String = "",
        val isSaving: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false
    ) {
        val hasUnsavedChanges: Boolean get() = booking != null && summary.trim() != booking.summary

        val canSave: Boolean get() = hasUnsavedChanges && !isSaving
    }

    sealed interface Intent {
        data class Load(val bookingId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnSummaryChanged(val text: String) : Intent
        data object OnSaveClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
