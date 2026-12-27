package com.example.coach.feature.coachhome

import com.example.coach.designsystem.components.CoachSnackbarType

/** Celebrates that coachees can book the coach from now on, and offers to tell them. */
interface CoachReadyContract {
    data class State(
        val name: String = "",
        val photoRef: String? = null,
        val isPreparingShare: Boolean = false
    )

    sealed interface Intent {
        data object OnShareClicked : Intent
        data object OnDoneClicked : Intent
    }

    sealed interface Effect {
        data class ShareText(val text: String) : Effect
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
