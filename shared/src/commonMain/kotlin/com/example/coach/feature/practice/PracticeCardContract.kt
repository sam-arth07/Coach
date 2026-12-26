package com.example.coach.feature.practice

import com.example.coach.core.model.OwnPracticeTask
import com.example.coach.designsystem.components.CoachSnackbarType

/** The card on a learner's home screen with what their coaches gave them to practise. */
interface PracticeCardContract {
    data class Item(val task: OwnPracticeTask, val isDone: Boolean = false)

    data class State(
        /** What was ticked off stays, so that it can be undone, until the screen is shown again. */
        val items: List<Item> = emptyList(),
        val savingIds: Set<String> = emptySet()
    ) {
        val left: Int get() = items.count { !it.isDone }

        val isAllDone: Boolean get() = items.isNotEmpty() && left == 0
    }

    sealed interface Intent {
        data object OnShown : Intent
        data class OnDoneChanged(val taskId: String, val isDone: Boolean) : Intent
        data class OnTaskClicked(val threadId: String) : Intent
    }

    sealed interface Effect {
        data class NavigateToPractice(val threadId: String) : Effect
        data class ShowSnackbar(val message: String, val type: CoachSnackbarType = CoachSnackbarType.Error) : Effect
    }
}
