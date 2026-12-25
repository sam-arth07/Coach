package com.example.coach.feature.coachhome

import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.ProfileSection
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Coach Home Screen (trainer-side dashboard,
 * centered on profile completion until the profile is 100% done).
 */
interface CoachHomeContract {
    data class State(
        val profile: CoachProfile? = null,
        val photoBytes: ByteArray? = null,
        // Real numbers from the coach-side query inbox.
        val requestCount: Int = 0,
        val unreadCount: Int = 0,
        // Coarse, computed-on-load % of threads with at least one coach reply.
        // Null until the first batch computation completes (or there are no
        // threads yet). Deliberately not a live ticker — see
        // docs/prd-coach-visibility.md G2.
        val replyRatePercent: Int? = null,
        val isLoading: Boolean = true,
        val error: String? = null
    )

    sealed interface Intent {
        data class OnChecklistItemClicked(val section: ProfileSection?) : Intent
        data object OnEditProfileClicked : Intent
        data object OnProfileClicked : Intent
        data object OnAvailabilityToggled : Intent
        data object OnQueriesClicked : Intent
        data object OnGalleryClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class NavigateToEditProfile(val section: ProfileSection?) : Effect
        data object NavigateToCoachProfile : Effect
        data object NavigateToQueries : Effect
        data object NavigateToGallery : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
