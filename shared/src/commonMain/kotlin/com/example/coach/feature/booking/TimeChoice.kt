package com.example.coach.feature.booking

import com.example.coach.core.model.FreeTimes
import com.example.coach.core.time.dateIn
import kotlin.math.abs
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil

/** A coach's free times and which one the learner picked. */
data class TimeChoice(
    val sessionMinutes: Int = 0,
    val freeTimes: List<Long> = emptyList(),
    val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    val selectedDay: LocalDate? = null,
    val selectedTime: Long? = null,
    /** The time that someone else booked while the learner was deciding. */
    val takenTime: Long? = null
) {
    val days: List<LocalDate> get() = freeTimes.map { it.dateIn(timeZone) }.distinct()

    val timesOnSelectedDay: List<Long> get() = freeTimes.filter { it.dateIn(timeZone) == selectedDay }

    /** Starts on the free day that is nearest to [time], for moving a session that is weeks ahead. */
    fun startingNear(time: Long): TimeChoice {
        val day = time.dateIn(timeZone)
        return copy(selectedDay = days.minByOrNull { abs(day.daysUntil(it)) })
    }

    fun withDay(day: LocalDate): TimeChoice = copy(selectedDay = day, selectedTime = null)

    fun withTime(time: Long): TimeChoice = copy(selectedTime = time, takenTime = null)

    /** Stays on the selected day while it has a free time, and forgets a selected time that is gone. */
    fun withFreeTimes(free: FreeTimes): TimeChoice {
        val updated = copy(
            sessionMinutes = free.sessionMinutes ?: sessionMinutes,
            freeTimes = free.startsAtEpochMs,
            selectedTime = selectedTime.takeIf { it in free.startsAtEpochMs }
        )
        return updated.copy(selectedDay = selectedDay?.takeIf { it in updated.days } ?: updated.days.firstOrNull())
    }

    /** Someone else was faster, so shows what is left on that day. */
    fun withTaken(time: Long): TimeChoice = copy(takenTime = time, selectedDay = time.dateIn(timeZone))
        .withFreeTimes(FreeTimes(sessionMinutes, freeTimes - time))
}
