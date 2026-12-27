package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.time.dateIn
import kotlin.time.Clock

internal fun sessionCount(count: Int): String = if (count == 1) "1 session" else "$count sessions"

/** Sessions that have started aren't cancelled by a day off. */
internal fun Booking.isStillAhead(nowEpochMs: Long): Boolean = startsAtEpochMs > nowEpochMs

/** Taking the day off that a session at [startsAtEpochMs] is on, or null while its time zone isn't known. */
internal fun SessionsContract.State.dayOffWith(startsAtEpochMs: Long): SessionsContract.DayOff? {
    val zone = hoursTimeZone ?: return null
    val day = startsAtEpochMs.dateIn(zone)
    val now = Clock.System.now().toEpochMilliseconds()
    val sessions = upcoming.orEmpty().count { it.isStillAhead(now) && it.startsAtEpochMs.dateIn(zone) == day }
    return SessionsContract.DayOff(day, sessions)
}
