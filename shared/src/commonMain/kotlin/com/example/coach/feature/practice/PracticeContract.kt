package com.example.coach.feature.practice

import com.example.coach.core.model.PracticeTask
import com.example.coach.designsystem.components.CoachSnackbarType

/** What a coach gave one learner to do between sessions, seen by either of them. */
interface PracticeContract {
    data class State(
        val isCoachView: Boolean = false,
        val tasks: List<PracticeTask> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
        /** The task the coach is writing. */
        val draft: String = "",
        val isAdding: Boolean = false,
        /** The learner's ticks that aren't saved yet. They show already. */
        val savingIds: Set<String> = emptySet(),
        /** The one the coach is asked about before it goes. */
        val removing: PracticeTask? = null,
        val isRemoving: Boolean = false,
        /** The learner ticked off the last one here. */
        val hasFinished: Boolean = false,
        val isConfirmingDiscard: Boolean = false
    ) {
        val toDo: List<PracticeTask> get() = tasks.filterNot { it.isDone }
        val done: List<PracticeTask> get() = tasks.filter { it.isDone }

        /** Not once something was taken back, or the coach gave something new. */
        val isCelebrating: Boolean get() = hasFinished && toDo.isEmpty()

        val hasUnsavedChanges: Boolean get() = draft.isNotBlank()

        val canAdd: Boolean get() = draft.isNotBlank() && !isAdding
    }

    sealed interface Intent {
        /** Also sent when the app is opened again, since the other side may have changed something. */
        data class Load(val threadId: String) : Intent
        data object OnRetryClicked : Intent
        data object OnBackClicked : Intent
        data class OnDoneChanged(val taskId: String, val isDone: Boolean) : Intent

        /** What only the coach can do. */
        sealed interface CoachIntent : Intent
        data class OnDraftChanged(val text: String) : CoachIntent
        data object OnAddClicked : CoachIntent
        data class OnRemoveClicked(val task: PracticeTask) : CoachIntent
        data object OnRemoveConfirmed : CoachIntent
        data object OnRemoveDismissed : CoachIntent
        data object OnDiscardConfirmed : CoachIntent
        data object OnDiscardDismissed : CoachIntent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(val message: String, val type: CoachSnackbarType = CoachSnackbarType.Error) : Effect
    }
}
