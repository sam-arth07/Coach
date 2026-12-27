package com.example.coach.feature.booking

import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate

/** The coach picks a time, free or outside their hours, and proposes it to a learner in their chat. */
interface SuggestTimeContract {
    data class State(
        val times: TimeChoice = TimeChoice(),
        /** Whether [times] are those outside the coach's hours, which only this learner can book. */
        val isOutsideHours: Boolean = false,
        val isSending: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null
    ) {
        /** Without hours there is no length for a session, and nothing can be booked. */
        val hasHours: Boolean get() = times.sessionMinutes > 0

        val canSend: Boolean get() = times.selectedTime != null && !isSending
    }

    sealed interface Intent {
        /** @param coachId The signed-in coach. */
        data class Load(val threadId: String, val coachId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnDaySelected(val day: LocalDate) : Intent
        data class OnTimeSelected(val startsAtEpochMs: Long) : Intent

        /** Changes between the free times and those outside the hours. */
        data object OnOtherTimesClicked : Intent
        data object OnSendClicked : Intent
        data object OnHoursClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object Sent : Effect
        data object NavigateToHours : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
