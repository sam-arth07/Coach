package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Clock

/** One session, seen by the coach or by the learner. */
interface SessionDetailContract {
    data class State(
        val isCoachView: Boolean = false,
        val booking: Booking? = null,
        val error: String? = null,
        val isConfirmingCancel: Boolean = false,
        val cancelReason: String = "",
        val isCancelling: Boolean = false
    ) {
        val canCancel: Boolean get() = booking?.canCancel(Clock.System.now().toEpochMilliseconds()) == true

        /** Only the learner moves a session, because the coach doesn't know when they are free. */
        val canMove: Boolean get() = !isCoachView && canCancel && booking?.accountDeleted == false

        /** Learners rate a coach once a session took place. */
        val canRate: Boolean
            get() = !isCoachView && booking != null && !booking.accountDeleted &&
                booking.status == BookingStatus.CONFIRMED && !booking.upcoming

        /** Learners pick another time with the same coach once this one is over or cancelled. */
        val canBookAgain: Boolean
            get() = !isCoachView && booking != null && !booking.accountDeleted && !booking.upcoming
    }

    sealed interface Intent {
        data class Load(val bookingId: String) : Intent
        data object OnRetryClicked : Intent
        data object OnMessageClicked : Intent
        data object OnRateClicked : Intent
        data object OnBookAgainClicked : Intent
        data object OnChangeTimeClicked : Intent
        data object OnCancelClicked : Intent
        data class OnCancelReasonChanged(val text: String) : Intent
        data object OnCancelConfirmed : Intent
        data object OnCancelDismissed : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class NavigateToChat(val threadId: String, val rate: Boolean = false) : Effect
        data class NavigateToBookSession(val coachId: String) : Effect
        data class NavigateToMoveSession(val bookingId: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
