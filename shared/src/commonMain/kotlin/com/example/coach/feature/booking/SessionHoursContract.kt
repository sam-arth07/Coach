package com.example.coach.feature.booking

import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.HoursWindow
import com.example.coach.core.model.MINUTES_PER_DAY
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** How far apart the times are that a coach can pick from. */
private const val STEP_MINUTES = 30

/** The coach sets how long a session is and when they can be booked. */
interface SessionHoursContract {

    /** One end of a window, whose time is being picked. */
    data class Picking(val index: Int, val isStart: Boolean)

    data class State(
        val hours: BookingHours = BookingHours(),
        /** The hours as they were loaded; null until then. */
        val saved: BookingHours? = null,
        /** The zone this phone is in, which can differ from the one the hours are in. */
        val phoneTimeZone: String = "",
        val picking: Picking? = null,
        val isPickingDayOff: Boolean = false,
        val isSaving: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false
    ) {
        val hasUnsavedChanges: Boolean get() = saved != null && saved != hours

        val problem: String? get() = hours.problem()

        val canSave: Boolean get() = hasUnsavedChanges && problem == null && !isSaving

        /** Each day that has hours, in week order, with the position of its windows in [hours]. */
        val days: Map<DayOfWeek, List<IndexedValue<HoursWindow>>>
            get() = DayOfWeek.entries
                .associateWith { day -> hours.windows.withIndex().filter { it.value.day == day } }
                .filterValues { it.isNotEmpty() }

        val freeDays: List<DayOfWeek> get() = DayOfWeek.entries - days.keys

        /** What can be picked for [picking]. An end comes after its start. */
        val pickableMinutes: List<Int>
            get() {
                val window = picking?.let { hours.windows.getOrNull(it.index) } ?: return emptyList()
                return if (picking.isStart) {
                    (0..<MINUTES_PER_DAY step STEP_MINUTES).toList()
                } else {
                    (STEP_MINUTES..MINUTES_PER_DAY step STEP_MINUTES).filter { it > window.startMinute }
                }
            }
    }

    sealed interface Intent {
        data object OnRetryClicked : Intent

        /** One that changes the hours by itself. */
        sealed interface Edit : Intent
        data class OnLengthSelected(val minutes: Int) : Edit
        data class OnDayAdded(val day: DayOfWeek) : Edit
        data class OnMoreHoursClicked(val day: DayOfWeek) : Edit
        data class OnWindowRemoved(val index: Int) : Edit
        data class OnDayOffPicked(val date: LocalDate) : Edit
        data class OnDayOffRemoved(val date: LocalDate) : Edit
        data class OnMeetingLinkChanged(val text: String) : Edit
        data class OnAddressChanged(val text: String) : Edit

        data class OnTimeClicked(val picking: Picking) : Intent
        data class OnTimePicked(val minute: Int) : Intent
        data object OnAddDayOffClicked : Intent
        data object OnPickerDismissed : Intent
        data object OnUsePhoneTimeZoneClicked : Intent
        data object OnSaveClicked : Intent
        data object OnCloseTimeClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToSessionTimes : Effect

        /** These hours were the last thing missing before coachees can book. */
        data object NavigateToReady : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}

/** A free stretch after the last one of the day, or null when the day is full. */
internal fun BookingHours.nextWindow(day: DayOfWeek): HoursWindow? {
    val lastEnd = windows.filter { it.day == day }.maxOfOrNull { it.endMinute } ?: return HoursWindow(day, 9 * 60, 12 * 60)
    val start = lastEnd + 60
    val end = minOf(start + 120, MINUTES_PER_DAY)
    return HoursWindow(day, start, end).takeIf { end - start >= (sessionMinutes ?: 0) }
}
