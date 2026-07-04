package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach

/**
 * MVI Contract for the per-category Coach List Screen.
 */
interface CoachListContract {
    data class State(
        val categoryName: String = "",
        val coaches: List<Coach> = emptyList(),
        val filteredCoaches: List<Coach> = emptyList(),
        val selectedDeliveryTab: Int = 0, // 0 = All, 1 = Remote, 2 = In person
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        data class Load(val categoryId: String) : Intent
        data class OnDeliveryFilterChanged(val tabIndex: Int) : Intent
        data class OnCoachClicked(val coachId: String) : Intent
        data object OnBackClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class NavigateToCoachDetail(val coachId: String) : Effect
        data object NavigateBack : Effect
    }
}
