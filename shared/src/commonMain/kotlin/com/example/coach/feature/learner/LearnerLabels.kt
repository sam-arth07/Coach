package com.example.coach.feature.learner

import com.example.coach.core.model.ListedLearner
import com.example.coach.core.time.nearStartLabel
import com.example.coach.core.time.startLabel
import kotlinx.datetime.TimeZone

/** "Next: Tomorrow, 5:00 PM", or when the last one was if nothing is booked. */
internal fun ListedLearner.sessionLabel(nowEpochMs: Long, timeZone: TimeZone): String = when {
    nextSessionAtEpochMs != null && nextSessionAtEpochMs <= nowEpochMs -> "Session happening now"
    nextSessionAtEpochMs != null -> "Next: ${nextSessionAtEpochMs.nearStartLabel(nowEpochMs, timeZone)}"
    lastSessionAtEpochMs != null -> "Nothing booked. Last: ${lastSessionAtEpochMs.startLabel(timeZone)}"
    else -> "Nothing booked"
}

internal fun ListedLearner.unpaidLabel(): String? = when (unpaidSessions) {
    0 -> null
    1 -> "1 session not paid yet"
    else -> "$unpaidSessions sessions not paid yet"
}
