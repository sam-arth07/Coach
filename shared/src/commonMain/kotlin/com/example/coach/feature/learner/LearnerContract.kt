package com.example.coach.feature.learner

import com.example.coach.core.model.Learner
import com.example.coach.designsystem.components.CoachSnackbarType

/** What a coach knows about one learner: the sessions so far and their own note. */
interface LearnerContract {
    /** The coach is changing the number of prepaid sessions from [was], the one they saw. */
    data class PrepaidEdit(val was: Int, val sessions: Int = was, val isSaving: Boolean = false, val error: String? = null)

    data class State(
        val learner: Learner? = null,
        val note: String = "",
        val isSaving: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false,
        val prepaidEdit: PrepaidEdit? = null
    ) {
        val hasUnsavedChanges: Boolean get() = learner != null && note.trim() != learner.note

        val canSave: Boolean get() = hasUnsavedChanges && !isSaving
    }

    sealed interface Intent {
        /** Also sent when the screen is shown again. */
        data class Load(val threadId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnNoteChanged(val text: String) : Intent
        data object OnSaveClicked : Intent
        data object OnPracticeClicked : Intent

        sealed interface PrepaidIntent : Intent
        data object OnPrepaidClicked : PrepaidIntent
        data class OnPrepaidChanged(val sessions: Int) : PrepaidIntent
        data object OnPrepaidConfirmed : PrepaidIntent
        data object OnPrepaidDismissed : PrepaidIntent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class NavigateToPractice(val threadId: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
