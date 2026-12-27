package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach
import com.example.coach.core.model.NextFree

/**
 * MVI Contract for the per-category (or all-coaches) Coach List Screen.
 *
 * [Intent.Load] accepts a nullable [categoryId]; null means "browse all coaches".
 * The integrator must make the [Routes.CoachList.categoryId] field nullable and
 * call Load(null) when no category context is needed.
 */
interface CoachListContract {

    data class State(
        val categoryName: String = "",
        val coaches: List<Coach> = emptyList(),
        val filteredCoaches: List<Coach> = emptyList(),
        val savedIds: Set<String> = emptySet(),
        /** When each coach can be booked next, by their id. Empty until it has loaded. */
        val nextFree: Map<String, NextFree> = emptyMap(),
        val filters: CoachFilters = CoachFilters(),
        /** What the sheet with the filters shows first, null while it is closed. */
        val openFilterSection: FilterSection? = null,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        /** [categoryId] null = load all coaches. */
        data class Load(val categoryId: String?) : Intent
        data class OnCoachClicked(val coachId: String) : Intent
        data class OnSaveClicked(val coach: Coach) : Intent
        data object OnBackClicked : Intent
        data object Refresh : Intent

        // Filter sheet
        data class OnFilterChipClicked(val section: FilterSection) : Intent
        data object OnFilterSheetDismissed : Intent
        data class OnFiltersApplied(val filters: CoachFilters) : Intent
    }

    sealed interface Effect {
        data class NavigateToCoachDetail(val coachId: String) : Effect
        data object NavigateBack : Effect
        data object NavigateToWelcome : Effect
        data class ShowSnackbar(val message: String) : Effect
    }
}
