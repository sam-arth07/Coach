package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate

/** The learner picks a free time of one coach, checks it and books it. */
interface BookSessionContract {
    data class State(
        val coach: Coach? = null,
        val times: TimeChoice = TimeChoice(),
        /** Null while a coach who offers both hasn't been given one yet. */
        val deliveryMode: DeliveryMode? = null,
        val note: String = "",
        /** The later weeks in which the coach is free at the picked time, and the ones to book with it. */
        val laterWeeks: List<Long> = emptyList(),
        val pickedWeeks: Set<Long> = emptySet(),
        /** On the second step, "Check and book". */
        val isReviewing: Boolean = false,
        val isBooking: Boolean = false,
        /** The session, or the first of them, once it is booked. Then nothing can be changed here any more. */
        val booked: Booking? = null,
        /** How many of the booked ones turned out to be prepaid. Null while that isn't known. */
        val bookedPrepaid: Int? = null,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false,
        /** With nothing free, the learner can ask to be told once there is. */
        val isAlertOn: Boolean = false,
        val isSavingAlert: Boolean = false,
        /** The learner's conversation with this coach, null if they have none. */
        val threadId: String? = null,
        /** How many sessions with this coach the learner has paid for in advance. 0 as well if that couldn't be loaded. */
        val prepaid: Int = 0
    ) {
        val sessionCount: Int get() = 1 + pickedWeeks.size

        /** How many of [sessionCount] are paid for already. */
        val prepaidCount: Int get() = minOf(prepaid, sessionCount)

        val hasToPickMode: Boolean get() = coach?.deliveryMode == DeliveryMode.BOTH

        /** Without session hours no time can become free. */
        val canAskForAlert: Boolean get() = coach != null && times.freeTimes.isEmpty() && times.sessionMinutes > 0

        /** A coach who takes a break can only be written to by people they already talk to. */
        val canAskForTime: Boolean get() = coach != null && (coach.acceptingRequests || threadId != null)

        val canBook: Boolean
            get() = coach != null && times.selectedTime != null && deliveryMode != null && !isBooking && booked == null

        /** Going back one step keeps everything, leaving the screen would lose the note. */
        val shouldHandleBack: Boolean get() = isReviewing || booked != null || note.isNotBlank()
    }

    sealed interface Intent {
        /** @param startsAtEpochMs The time that was already picked, which leaves only the last step. */
        data class Load(val coachId: String, val startsAtEpochMs: Long? = null) : Intent
        data object OnRetryClicked : Intent

        /** Something the learner picks or types. */
        sealed interface Edit : Intent
        data class OnDaySelected(val day: LocalDate) : Edit
        data class OnTimeSelected(val startsAtEpochMs: Long) : Edit
        data object OnContinueClicked : Intent
        data class OnWeekToggled(val startsAtEpochMs: Long) : Edit
        data class OnModeSelected(val mode: DeliveryMode) : Edit
        data class OnNoteChanged(val text: String) : Edit
        data object OnBookClicked : Intent
        data object OnCalendarAppMissing : Intent
        data object OnAlertClicked : Intent

        /** None of the free times suit the learner. */
        data object OnAskForTimeClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToSessions : Effect

        /** @param threadId The conversation to write [draft] in, null to start one. */
        data class NavigateToMessage(val coachId: String, val threadId: String?, val draft: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
