package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.time.dateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

private const val MINUTE_MS = 60_000L
private const val DAYS_AHEAD = 14
private const val STEP_MINUTES = 30

/** An hour of notice, and a while to send it in. */
private const val NOTICE_MS = 65 * MINUTE_MS

/** From 5 AM to 10 PM. Nobody looks for a session at night in a long list. */
private val startMinutes = 5 * 60..22 * 60 step STEP_MINUTES

/**
 * What a coach can suggest whatever their hours say: every half hour that doesn't run into one of their
 * [sessions]. The backend still refuses the times that the coach closed.
 *
 * @param daysOff In [hoursTimeZone], like the last day that can be booked.
 */
internal fun timesToSuggest(
    nowEpochMs: Long,
    timeZone: TimeZone,
    hoursTimeZone: TimeZone,
    sessionMinutes: Int,
    daysOff: List<LocalDate>,
    sessions: List<Booking>
): List<Long> {
    val length = sessionMinutes * MINUTE_MS
    val today = nowEpochMs.dateIn(timeZone)
    val end = nowEpochMs.dateIn(hoursTimeZone).plus(DAYS_AHEAD, DateTimeUnit.DAY)
    return (0..DAYS_AHEAD)
        .flatMap { ahead ->
            val day = today.plus(ahead, DateTimeUnit.DAY)
            startMinutes.map { LocalDateTime(day, LocalTime(it / 60, it % 60)).toInstant(timeZone).toEpochMilliseconds() }
        }
        .filter { start ->
            val day = start.dateIn(hoursTimeZone)
            start >= nowEpochMs + NOTICE_MS && day < end && day !in daysOff &&
                sessions.none { it.startsAtEpochMs < start + length && start < it.endsAtEpochMs }
        }
}
