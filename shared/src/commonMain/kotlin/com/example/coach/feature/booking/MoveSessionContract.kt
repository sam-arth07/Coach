package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate

/** The learner gives a session they booked another free time of the coach. */
interface MoveSessionContract {
    data class State(
        val booking: Booking? = null,
        val times: TimeChoice = TimeChoice(),
        val isMoving: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null
    ) {
        val canMove: Boolean get() = booking != null && times.selectedTime != null && !isMoving
    }

    sealed interface Intent {
        data class Load(val bookingId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnDaySelected(val day: LocalDate) : Intent
        data class OnTimeSelected(val startsAtEpochMs: Long) : Intent
        data object OnMoveClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
