package com.example.coach.feature.booking

import com.example.coach.core.model.OwnTime
import com.example.coach.core.time.dateIn
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The coach closes single times of the next two weeks, or opens them again. */
interface SessionTimesContract {
    data class State(
        val times: List<OwnTime> = emptyList(),
        /** What was tapped and isn't saved yet: whether the time is to be closed. */
        val pending: Map<Long, Boolean> = emptyMap(),
        val pickedDay: LocalDate? = null,
        val timeZone: TimeZone = TimeZone.currentSystemDefault(),
        val isLoading: Boolean = true,
        val error: String? = null
    ) {
        val days: List<LocalDate> get() = times.map { it.startsAtEpochMs.dateIn(timeZone) }.distinct()

        val selectedDay: LocalDate? get() = pickedDay?.takeIf { it in days } ?: days.firstOrNull()

        /** The times on [selectedDay], as they will be once [pending] is saved. */
        val shownTimes: List<OwnTime>
            get() = times.filter { it.startsAtEpochMs.dateIn(timeZone) == selectedDay }
                .map { it.copy(closed = pending[it.startsAtEpochMs] ?: it.closed) }
    }

    sealed interface Intent {
        data object Load : Intent
        data class OnDaySelected(val day: LocalDate) : Intent
        data class OnTimeClicked(val time: OwnTime) : Intent
        data object OnHoursClicked : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToHours : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
