package com.example.coach.feature.learner

import com.example.coach.core.model.ListedLearner
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.nearStartLabel
import kotlinx.datetime.TimeZone

/** Most people meet weekly, so by now they have left out at least one. */
private const val AWAY_AFTER_MS = 14L * 24 * 60 * 60_000

/** They came before, not lately, and nothing is booked. */
internal fun ListedLearner.isAway(nowEpochMs: Long): Boolean =
    !accountDeleted && nextSessionAtEpochMs == null &&
        lastSessionAtEpochMs != null && nowEpochMs - lastSessionAtEpochMs >= AWAY_AFTER_MS

/** A message the coach can change before sending it. */
internal fun ListedLearner.askBack(): String {
    val firstName = name.trim().substringBefore(' ')
    val greeting = if (firstName.isEmpty()) "Hi!" else "Hi $firstName!"
    return "$greeting It's been a while since our last session. Would you like to book another one?"
}

/** "Next: Tomorrow, 5:00 PM", or when the last one was if nothing is booked. */
internal fun ListedLearner.sessionLabel(nowEpochMs: Long, timeZone: TimeZone): String = when {
    nextSessionAtEpochMs != null && nextSessionAtEpochMs <= nowEpochMs -> "Session happening now"
    nextSessionAtEpochMs != null -> "Next: ${nextSessionAtEpochMs.nearStartLabel(nowEpochMs, timeZone)}"
    lastSessionAtEpochMs != null -> "Last session: ${lastSessionAtEpochMs.dateIn(timeZone).dateLabel()}"
    else -> "Nothing booked"
}

internal fun ListedLearner.unpaidLabel(): String? = when (unpaidSessions) {
    0 -> null
    1 -> "1 session not paid yet"
    else -> "$unpaidSessions sessions not paid yet"
}

/** "3 prepaid sessions left". */
internal fun prepaidLabel(sessions: Int): String = when (sessions) {
    0 -> "No prepaid sessions left"
    1 -> "1 prepaid session left"
    else -> "$sessions prepaid sessions left"
}

internal fun ListedLearner.goalLabel(): String? = "Goal: $goal".takeIf { goal.isNotBlank() }

/** How the practice between sessions goes. Null if there is nothing to say. */
internal fun practiceLabel(toDo: Int, done: Int): String? = when {
    toDo > 0 && done > 0 -> "Practice: $done of ${toDo + done} done"
    toDo > 0 -> "Practice: $toDo to do"
    done > 0 -> "Practice: all done"
    else -> null
}
