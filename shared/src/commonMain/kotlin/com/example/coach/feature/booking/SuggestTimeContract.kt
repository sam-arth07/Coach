package com.example.coach.feature.booking

import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate

/** The coach picks one of their free times and proposes it to a learner in their chat. */
interface SuggestTimeContract {
    data class State(
        val times: TimeChoice = TimeChoice(),
        val isSending: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null
    ) {
        val canSend: Boolean get() = times.selectedTime != null && !isSending
    }

    sealed interface Intent {
        /** @param coachId The signed-in coach. */
        data class Load(val threadId: String, val coachId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnDaySelected(val day: LocalDate) : Intent
        data class OnTimeSelected(val startsAtEpochMs: Long) : Intent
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
