package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.Coach
import com.example.coach.core.model.inRupees
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import kotlinx.datetime.TimeZone

private const val MINUTE_MS = 60_000L
private const val LATE_FROM_MS = 60 * MINUTE_MS
private const val LATE_UNTIL_MS = 15 * MINUTE_MS

private fun greeting(name: String): String = name.trim().substringBefore(' ').let { if (it.isEmpty()) "Hi!" else "Hi $it!" }

/** From an hour before the session until the other person has waited for a while. */
internal fun Booking.canSayLate(nowEpochMs: Long): Boolean =
    upcoming && !accountDeleted && nowEpochMs in (startsAtEpochMs - LATE_FROM_MS)..(startsAtEpochMs + LATE_UNTIL_MS)

/** A message they can change before sending it, like the one below. */
internal fun Booking.runningLate(isCoachView: Boolean): String =
    "${greeting(otherName(isCoachView))} I'm running about 10 minutes late for our session, sorry about that."

/** From a learner who wants to book, but not at a time that is free. They can add when they have time. */
internal fun Coach.askForTime(hasFreeTimes: Boolean): String {
    val problem = if (hasFreeTimes) "none of your free times work for me" else "you have no free times right now"
    return "${greeting(name)} I'd like to book a session, but $problem. Could we find another time?"
}

/** How a coach welcomes someone new, who may not have said yet what they are after. */
internal fun Booking.welcome(goal: String): String {
    val question = " What would you most like to work on?".takeIf { goal.isBlank() && note.isBlank() }.orEmpty()
    return "${greeting(coacheeName)} Thanks for booking, I'm looking forward to our first session.$question"
}

/** What a coach writes about money that hasn't arrived. */
internal fun Booking.paymentReminder(
    timeZone: TimeZone
): String = "${greeting(coacheeName)} I haven't got the ${price.toLong().inRupees()} for our session on " +
    "${startsAtEpochMs.dateIn(timeZone).dateLabel()} yet. Could you send it when you have a moment?"
