package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/** How long before a session, and how far ahead, the backend lets people book. */
private val minNotice = 1.hours
private val bookingAhead = 14.days

/** After this long, a learner has probably stopped or moved on. */
private val worthRepeating = 30.days

/** The latest of these past sessions that the learner may want another one of, if there is one. */
internal fun List<Booking>.lastToRepeat(now: Instant): Booking? = this
    .filter { it.status == BookingStatus.CONFIRMED && !it.accountDeleted }
    .maxByOrNull { it.startsAtEpochMs }
    ?.takeIf { now - Instant.fromEpochMilliseconds(it.endsAtEpochMs) < worthRepeating }

/**
 * The next time on the same weekday and hour as this session, at least a week
 * after it. Null if that is too far ahead to be booked yet.
 */
internal fun Booking.sameTimeNextWeek(now: Instant, timeZone: TimeZone): Long? {
    val start = Instant.fromEpochMilliseconds(startsAtEpochMs)
    return generateSequence(1) { it + 1 }
        // Weeks on the calendar, so the hour stays the same when the clocks change.
        .map { start.plus(it, DateTimeUnit.WEEK, timeZone) }
        .first { it >= now + minNotice }
        .takeIf { it < now + bookingAhead }
        ?.toEpochMilliseconds()
}
