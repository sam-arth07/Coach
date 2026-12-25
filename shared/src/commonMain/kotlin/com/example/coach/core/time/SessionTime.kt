package com.example.coach.core.time

import com.example.coach.core.model.MINUTES_PER_DAY
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private fun String.shortName(): String = take(3).lowercase().replaceFirstChar { it.uppercase() }

private fun Long.inZone(timeZone: TimeZone): LocalDateTime = Instant.fromEpochMilliseconds(this).toLocalDateTime(timeZone)

private val LocalDateTime.minuteOfDay: Int get() = hour * 60 + minute

/** The day an instant falls on. */
fun Long.dateIn(timeZone: TimeZone): LocalDate = inZone(timeZone).date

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
fun rangeLabel(startEpochMs: Long, endEpochMs: Long, timeZone: TimeZone): String {
    val start = startEpochMs.inZone(timeZone)
    val end = endEpochMs.inZone(timeZone).minuteOfDay
    val from = if (amPm(start.minuteOfDay) == amPm(end)) clock(start.minuteOfDay) else minuteLabel(start.minuteOfDay)
    return "${start.date.dateLabel()}, $from to ${minuteLabel(end)}"
}
