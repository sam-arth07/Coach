package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach

/**
 * MVI Contract for the Coachee Home Screen (learner-side discovery).
 */
interface CoacheeHomeContract {
    data class State(
        val greetingName: String = "there",
        val isGuest: Boolean = false,
        val categories: List<Category> = emptyList(),
        val featuredCoaches: List<Coach> = emptyList(),
        val searchQuery: String = "",
        val searchResults: List<Coach> = emptyList(),
        val isSearching: Boolean = false,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        data class OnSearchQueryChanged(val query: String) : Intent
        data class OnCategoryClicked(val categoryId: String) : Intent
        data class OnCoachClicked(val coachId: String) : Intent
        data object OnGalleryClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class NavigateToCoachList(val categoryId: String) : Effect
        data class NavigateToCoachDetail(val coachId: String) : Effect
        data object NavigateToGallery : Effect
    }
}
