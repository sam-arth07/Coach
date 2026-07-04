package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Coach Detail Screen.
 */
interface CoachDetailContract {
    data class State(
        val coach: Coach? = null,
        val categoryNames: List<String> = emptyList(),
        val isGuest: Boolean = false,
        val isRequesting: Boolean = false,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        data class Load(val coachId: String) : Intent
        data object OnRequestSessionClicked : Intent
        data object OnBackClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
        data object NavigateBack : Effect
    }
}
