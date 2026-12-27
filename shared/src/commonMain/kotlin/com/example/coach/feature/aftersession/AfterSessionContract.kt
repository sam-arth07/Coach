package com.example.coach.feature.aftersession

import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * The card on both home screens about a session that just took place. The learner is asked
 * to rate it, the coach to write a summary and to note the payment.
 */
interface AfterSessionContract {
    data class State(
        /** Null while there is nothing to ask. */
        val session: Booking? = null,
        val isCoachView: Boolean = false,
        val isSavingPaid: Boolean = false
    )

    sealed interface Intent {
        /** The home screen is on, also again after something was done on another one. */
        data object OnShown : Intent
        data object OnSessionClicked : Intent
        data object OnSummaryClicked : Intent
        data object OnPaidClicked : Intent
        data class OnRated(val rating: Int) : Intent

        /** Not to be asked about this session or an earlier one any more. */
        data object OnDismissed : Intent
    }

    sealed interface Effect {
        data class NavigateToSession(val bookingId: String) : Effect
        data class NavigateToSummary(val bookingId: String) : Effect

        /** Nothing is public before the learner has sent it there. */
        data class NavigateToRating(val threadId: String, val rating: Int) : Effect
        data class ShowSnackbar(val message: String, val type: CoachSnackbarType = CoachSnackbarType.Info) : Effect
    }
}
