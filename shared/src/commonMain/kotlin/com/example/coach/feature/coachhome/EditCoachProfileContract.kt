package com.example.coach.feature.coachhome

import com.example.coach.core.model.Category
import com.example.coach.core.model.ProfileSection
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Edit Coach Profile Screen — a single scrollable form
 * covering every checklist section of the coach's profile.
 */
interface EditCoachProfileContract {
    data class State(
        val bio: String = "",
        val selectedCategoryIds: Set<String> = emptySet(),
        val experienceYears: Int = 0, // 0 means "not set yet"
        val priceText: String = "",
        val availabilityEnabled: Boolean = false,
        val allCategories: List<Category> = emptyList(),
        val focusSection: ProfileSection? = null,
        val isLoading: Boolean = true,
        val isSaving: Boolean = false
    )

    sealed interface Intent {
        data class Load(val section: ProfileSection?) : Intent
        data class OnBioChanged(val bio: String) : Intent
        data class OnCategoryToggled(val categoryId: String) : Intent
        data class OnExperienceChanged(val years: Int) : Intent
        data class OnPriceChanged(val text: String) : Intent
        data object OnAvailabilityToggled : Intent
        data object OnSaveClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
