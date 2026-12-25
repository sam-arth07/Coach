package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach
import com.example.coach.core.model.Review
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Coach Detail Screen (Playo-style revamp).
 */
interface CoachDetailContract {
    data class State(
        val coach: Coach? = null,
        val categoryNames: List<String> = emptyList(),
        /** When the coach can be booked next; null if they can't be, or it couldn't be loaded. */
        val nextFreeTime: Long? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
        val reviews: List<Review> = emptyList(),
        val heroPage: Int = 0,
        val isShareSheetOpen: Boolean = false
    )

    sealed interface Intent {
        /** Sent every time the page is shown, also when coming back to it. */
        data class Load(val coachId: String) : Intent
        data object OnBookClicked : Intent
        data object OnSendInterestClicked : Intent
        data object OnAddNoteClicked : Intent
        data class OnHeroPageChanged(val page: Int) : Intent
        data object OnShareClicked : Intent
        data object OnShareSheetDismissed : Intent

        /** Clipboard is set by the Screen; VM shows "Link copied" snackbar. */
        data object OnCopyLinkClicked : Intent

        /** Platform share is triggered by the Screen; VM closes sheet. */
        data object OnShareExternalClicked : Intent
        data object OnBackClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
        data object NavigateBack : Effect
        data class NavigateToSendInterest(val coachId: String) : Effect
        data class NavigateToBookSession(val coachId: String) : Effect

        /** Where a guest signs in. */
        data object NavigateToWelcome : Effect
    }
}
