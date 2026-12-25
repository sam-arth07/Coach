package com.example.coach.feature.coachhome

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.SessionPackage
import com.example.coach.core.session.SessionState
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.DayOfWeek

/**
 * MVI Contract for the coach's own read-only profile screen — everything the
 * coach has entered across onboarding and profile editing in one place.
 */
interface CoachProfileContract {
    data class State(
        val photoRef: String? = null,
        val galleryRefs: List<String> = emptyList(),
        val name: String = "",
        val phone: String? = null,
        val bio: String = "",
        val categoryNames: List<String> = emptyList(),
        val experienceYears: Int? = null,
        val pricePerSession: Int? = null,
        val availabilitySet: Boolean = false,
        val packages: List<SessionPackage> = emptyList(),
        val sessionDays: List<DayOfWeek> = emptyList(),
        val audienceTypes: List<AudienceType> = emptyList(),
        val batchTypes: List<BatchType> = emptyList(),
        val completionPercent: Int = 0,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isSignOutDialogOpen: Boolean = false,
        val isSigningOut: Boolean = false,
        val isSwitchingRole: Boolean = false
    )

    sealed interface Intent {
        data object Load : Intent
        data object Retry : Intent
        data object OnEditClicked : Intent
        data object OnBackClicked : Intent
        data object OnSwitchToLearningClicked : Intent
        data object OnSignOutClicked : Intent
        data object OnSignOutConfirmed : Intent
        data object OnSignOutDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateToEdit : Effect
        data object NavigateBack : Effect

        /** The same person now uses the app as a learner. */
        data class RoleSwitched(val session: SessionState) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
