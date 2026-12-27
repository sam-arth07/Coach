package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.Earnings
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Everyone's own sessions. The same screen serves the coach and the learner. */
interface SessionsContract {
    /** A day the coach is about to take off, and how many sessions that cancels. */
    data class DayOff(val day: LocalDate, val sessions: Int, val isSaving: Boolean = false)

    data class State(
        val isCoachView: Boolean = false,
        /** Null until they have loaded. */
        val upcoming: List<Booking>? = null,
        /** Null until they have loaded. */
        val past: List<Booking>? = null,
        val pastTotal: Int = 0,
        /** Whether [past] has only the ones the coach wasn't paid for yet. */
        val isUnpaidOnly: Boolean = false,
        /** Null for a learner, and until it has loaded. */
        val earnings: Earnings? = null,
        val isLoadingMore: Boolean = false,
        /** Some of it couldn't be loaded, and [upcoming] may be from earlier. */
        val isOutOfDate: Boolean = false,
        val error: String? = null,
        /** The zone of the coach's hours, in which their days off are. Null for a learner, and until it has loaded. */
        val hoursTimeZone: TimeZone? = null,
        val dayOff: DayOff? = null,
        val dayOffReason: String = ""
    ) {
        /** Upcoming ones are worth showing before the past ones are there. */
        val isLoading: Boolean get() = error == null && (upcoming == null || (past == null && upcoming.isEmpty()))

        /** Until something took place there is nothing to add up. */
        val shownEarnings: Earnings? get() = earnings?.takeIf { it.monthSessions > 0 || it.unpaidSessions > 0 }
        val canFilterPast: Boolean get() = isUnpaidOnly || (earnings?.unpaidSessions ?: 0) > 0
        val hasMorePast: Boolean get() = past.orEmpty().size < pastTotal
    }

    sealed interface Intent {
        /** The screen is on, also again after the coach changed their hours. */
        data object OnShown : Intent
        data object OnRetryClicked : Intent
        data class OnSessionClicked(val bookingId: String) : Intent
        data object OnShowMoreClicked : Intent
        data class OnUnpaidOnlyChanged(val isUnpaidOnly: Boolean) : Intent

        /** What helps to get a first session: a coach for a learner, hours for a coach. */
        data object OnGetStartedClicked : Intent
        data object OnHoursClicked : Intent
        data object OnLearnersClicked : Intent
        data object OnCloseTimeClicked : Intent

        /** What a coach does who is ill. */
        sealed interface DayOffIntent : Intent

        /** @param startsAtEpochMs A session on that day. */
        data class OnTakeDayOffClicked(val startsAtEpochMs: Long) : DayOffIntent
        data class OnDayOffReasonChanged(val text: String) : DayOffIntent
        data object OnDayOffConfirmed : DayOffIntent
        data object OnDayOffDismissed : DayOffIntent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToHome : Effect
        data object NavigateToSessionHours : Effect
        data object NavigateToSessionTimes : Effect
        data object NavigateToLearners : Effect
        data class NavigateToSession(val bookingId: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
