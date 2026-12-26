package com.example.coach.feature.booking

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
        /** On the second step, "Check and book". */
        val isReviewing: Boolean = false,
        val isBooking: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false
    ) {
        val hasToPickMode: Boolean get() = coach?.deliveryMode == DeliveryMode.BOTH

        val canBook: Boolean
            get() = coach != null && times.selectedTime != null && deliveryMode != null && !isBooking

        /** Going back one step keeps everything, leaving the screen would lose the note. */
        val shouldHandleBack: Boolean get() = isReviewing || note.isNotBlank()
    }

    sealed interface Intent {
        /** @param startsAtEpochMs The time that was already picked, which leaves only the last step. */
        data class Load(val coachId: String, val startsAtEpochMs: Long? = null) : Intent
        data object OnRetryClicked : Intent
        data class OnDaySelected(val day: LocalDate) : Intent
        data class OnTimeSelected(val startsAtEpochMs: Long) : Intent
        data object OnContinueClicked : Intent
        data class OnModeSelected(val mode: DeliveryMode) : Intent
        data class OnNoteChanged(val text: String) : Intent
        data object OnBookClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToSessions : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
