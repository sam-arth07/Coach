package com.example.coach.feature.booking

import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.timeLabel
import kotlinx.datetime.TimeZone

/** More would be a long message, and the page has them all. */
private const val DAYS_TO_SHARE = 7

/**
 * A message with the coach's next free times, for whatever app they write to people in.
 *
 * @param pageUrl Where to book them, null if that isn't possible.
 */
internal fun freeTimesText(startsAtEpochMs: List<Long>, pageUrl: String?, timeZone: TimeZone): String {
    val byDay = startsAtEpochMs.groupBy { it.dateIn(timeZone) }.entries.take(DAYS_TO_SHARE)
    val days = byDay.joinToString("\n") { (day, times) -> "${day.dateLabel()}: ${timesLabel(times, timeZone)}" }
    val next = if (pageUrl == null) "Tell me which one suits you." else "Book yours here: $pageUrl"
    return "I'm free for a session at these times:\n\n$days\n\n$next"
}

/** "7, 8:30 AM, 5 PM" */
private fun timesLabel(startsAtEpochMs: List<Long>, timeZone: TimeZone): String = startsAtEpochMs
    .map { it.timeLabel(timeZone).replace(":00", "") }
    .groupBy({ it.substringAfter(' ') }, { it.substringBefore(' ') })
    .entries.joinToString(", ") { (amPm, times) -> "${times.joinToString(", ")} $amPm" }
