package com.example.coach.core.push

import com.example.coach.core.data.SavedSessions
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.time.timeLabel
import kmp.push.ScheduledNotification
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.TimeZone

/**
 * The backend reminds both sides within the hour before a session, but only while it is awake. Its
 * reminder takes the place of this one, so this comes when there should have been one already.
 */
private const val REMINDER_NOTICE_MS = 45 * 60_000L

/** From here on the backend may have reminded them, and whoever has the app open sees the session in it. */
private const val BACKEND_NOTICE_MS = 60 * 60_000L

/** What the phone should remind the signed-in person of by itself, in both roles. Empty once signed out. */
internal fun SavedSessions.reminders(session: SessionManager): Flow<List<ScheduledNotification>> =
    combine(session.pushUserId(), changes) { userId, _ ->
        if (userId == null) emptyList() else UserRole.entries.flatMap { role -> reminders(role) }
    }.distinctUntilChanged()

private fun SavedSessions.reminders(role: UserRole): List<ScheduledNotification> {
    val now = Clock.System.now().toEpochMilliseconds()
    return load(asCoach = role == UserRole.COACH)
        .filter { it.status == BookingStatus.CONFIRMED && !it.accountDeleted && it.startsAtEpochMs > now + BACKEND_NOTICE_MS }
        .map { it.reminder(role, TimeZone.currentSystemDefault()) }
}

/**
 * Like the backend's own (`internal/notification`), but it says the time, because it can be late.
 * The backend takes it back by its id, which has the time in it, so that moving a session keeps the new one.
 */
internal fun Booking.reminder(role: UserRole, timeZone: TimeZone): ScheduledNotification {
    val isCoachView = role == UserRole.COACH
    val other = otherName(isCoachView).ifBlank { if (isCoachView) "your coachee" else "your coach" }
    val place = if (deliveryMode == DeliveryMode.REMOTE) ", online" else ""
    return ScheduledNotification(
        id = "session-$id-$startsAtEpochMs",
        atEpochMs = startsAtEpochMs - REMINDER_NOTICE_MS,
        validUntilEpochMs = startsAtEpochMs,
        title = "Session with $other",
        body = "Starts at ${startsAtEpochMs.timeLabel(timeZone)}$place",
        data = mapOf("type" to "session", "bookingId" to id, "role" to role.name)
    )
}
