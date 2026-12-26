package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachSnackbarType

/** Everyone's own sessions. The same screen serves the coach and the learner. */
interface SessionsContract {
    data class State(
        val isCoachView: Boolean = false,
        /** Null until they have loaded. */
        val upcoming: List<Booking>? = null,
        /** Null until they have loaded. */
        val past: List<Booking>? = null,
        val pastTotal: Int = 0,
        val isLoadingMore: Boolean = false,
        val error: String? = null
    ) {
        val isLoading: Boolean get() = error == null && (upcoming == null || past == null)
        val hasMorePast: Boolean get() = past.orEmpty().size < pastTotal
    }

    sealed interface Intent {
        data object OnRetryClicked : Intent
        data class OnSessionClicked(val bookingId: String) : Intent
        data object OnShowMoreClicked : Intent

        /** What helps to get a first session: a coach for a learner, hours for a coach. */
        data object OnGetStartedClicked : Intent
        data object OnHoursClicked : Intent
        data object OnCloseTimeClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToHome : Effect
        data object NavigateToSessionHours : Effect
        data object NavigateToSessionTimes : Effect
        data class NavigateToSession(val bookingId: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
