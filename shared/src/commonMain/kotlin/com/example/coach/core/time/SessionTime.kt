package com.example.coach.core.time

import com.example.coach.core.model.Booking
import com.example.coach.core.model.MINUTES_PER_DAY
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private fun String.shortName(): String = take(3).lowercase().replaceFirstChar { it.uppercase() }

private fun Long.inZone(timeZone: TimeZone): LocalDateTime = Instant.fromEpochMilliseconds(this).toLocalDateTime(timeZone)

private val LocalDateTime.minuteOfDay: Int get() = hour * 60 + minute

/** The day an instant falls on. */
fun Long.dateIn(timeZone: TimeZone): LocalDate = inZone(timeZone).date

fun Long.hourIn(timeZone: TimeZone): Int = inZone(timeZone).hour

fun Long.isWeekendIn(timeZone: TimeZone): Boolean = dateIn(timeZone).dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** "Mon 28" */
fun LocalDate.dayLabel(): String = "${dayOfWeek.name.shortName()} $day"

/** "Mon 28 Dec" */
fun LocalDate.dateLabel(): String = "${dayLabel()} ${month.name.shortName()}"

/** A minute of the day as "7:00 AM". The midnight that ends a day reads as "12:00 AM". */
fun minuteLabel(minuteOfDay: Int): String = "${clock(minuteOfDay)} ${amPm(minuteOfDay)}"

private fun clock(minuteOfDay: Int): String {
    val hour = minuteOfDay / 60 % 12
    return "${if (hour == 0) 12 else hour}:${(minuteOfDay % 60).toString().padStart(2, '0')}"
}

private fun amPm(minuteOfDay: Int): String = if (minuteOfDay % MINUTES_PER_DAY < MINUTES_PER_DAY / 2) "AM" else "PM"

/** "8:00 AM" */
fun Long.timeLabel(timeZone: TimeZone): String = minuteLabel(inZone(timeZone).minuteOfDay)

/** "Mon 28 Dec, 8:00 AM" */
fun Long.startLabel(timeZone: TimeZone): String = "${dateIn(timeZone).dateLabel()}, ${timeLabel(timeZone)}"

/** "Mon 28 Dec, 8:00 to 9:00 AM" */
fun rangeLabel(startEpochMs: Long, endEpochMs: Long, timeZone: TimeZone): String =
    "${startEpochMs.dateIn(timeZone).dateLabel()}, ${timeRangeLabel(startEpochMs, endEpochMs, timeZone)}"

/** "8:00 to 9:00 AM" */
fun timeRangeLabel(startEpochMs: Long, endEpochMs: Long, timeZone: TimeZone): String {
    val start = startEpochMs.inZone(timeZone)
    val end = endEpochMs.inZone(timeZone).minuteOfDay
    val from = if (amPm(start.minuteOfDay) == amPm(end)) clock(start.minuteOfDay) else minuteLabel(start.minuteOfDay)
    return "$from to ${minuteLabel(end)}"
}

private const val MINUTE_MS = 60_000L

/** "Today", "Tomorrow" or "Mon 28 Dec" */
fun LocalDate.nearDateLabel(today: LocalDate): String = when (this) {
    today -> "Today"
    today.plus(1, DateTimeUnit.DAY) -> "Tomorrow"
    else -> dateLabel()
}

/** "Today, 5:00 PM", "Tomorrow, 5:00 PM" or "Mon 28 Dec, 5:00 PM" */
fun Long.nearStartLabel(nowEpochMs: Long, timeZone: TimeZone): String =
    "${dateIn(timeZone).nearDateLabel(nowEpochMs.dateIn(timeZone))}, ${timeLabel(timeZone)}"

/** The day each session starts on, with its sessions, in the order they are in. */
fun List<Booking>.byDay(timeZone: TimeZone): Map<LocalDate, List<Booking>> = groupBy { it.startsAtEpochMs.dateIn(timeZone) }

/** "Happening now", "In 25 minutes", "Today, 5:00 PM", "Tomorrow, 5:00 PM" or "Mon 28 Dec, 5:00 PM" */
fun Booking.untilStartLabel(nowEpochMs: Long, timeZone: TimeZone): String {
    // Rounded up, so that it never says 0.
    val minutesLeft = (startsAtEpochMs - nowEpochMs + MINUTE_MS - 1) / MINUTE_MS
    return when {
        minutesLeft <= 0 -> "Happening now"
        minutesLeft == 1L -> "In 1 minute"
        minutesLeft < 60 -> "In $minutesLeft minutes"
        else -> startsAtEpochMs.nearStartLabel(nowEpochMs, timeZone)
    }
}

/**
 * "Free today, 5 PM", "Free tomorrow, 5:30 PM" or "Free Wed 30, 5 PM", short enough for a card in a grid.
 * Null for a time that has passed since it was loaded.
 */
fun nextFreeLabel(startsAtEpochMs: Long?, nowEpochMs: Long, timeZone: TimeZone): String? {
    if (startsAtEpochMs == null || startsAtEpochMs <= nowEpochMs) return null
    val today = nowEpochMs.dateIn(timeZone)
    val date = startsAtEpochMs.dateIn(timeZone)
    val day = when (date) {
        today -> "today"
        today.plus(1, DateTimeUnit.DAY) -> "tomorrow"
        else -> date.dayLabel()
    }
    return "Free $day, ${startsAtEpochMs.timeLabel(timeZone).replace(":00", "")}"
}
