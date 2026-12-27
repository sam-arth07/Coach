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

/** The same for a session that the coach cancelled, counted from when it would have been. */
private val worthReplacing = 7.days

/** Less than a week, so that the weekly session before it doesn't count as its replacement. */
private val replacedWithin = 6.days

/** The latest of these past sessions that the learner may want another one of, if there is one. */
internal fun List<Booking>.lastToRepeat(now: Instant): Booking? = this
    .filter { !it.accountDeleted && (it.status == BookingStatus.CONFIRMED || it.needsNewTime(now, this)) }
    .maxByOrNull { it.startsAtEpochMs }
    ?.takeIf { now - Instant.fromEpochMilliseconds(it.endsAtEpochMs) < worthRepeating }

/**
 * The coach called it off, and the learner probably still wants it. If they did so themselves, they
 * don't. A session with the same coach among the [others] that was close to it, or later, took its place.
 */
private fun Booking.needsNewTime(now: Instant, others: List<Booking>): Boolean {
    val start = Instant.fromEpochMilliseconds(startsAtEpochMs)
    return cancelledByCoach == true && now - start < worthReplacing && others.none {
        it.status == BookingStatus.CONFIRMED && it.coachId == coachId &&
            Instant.fromEpochMilliseconds(it.startsAtEpochMs) > start - replacedWithin
    }
}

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
