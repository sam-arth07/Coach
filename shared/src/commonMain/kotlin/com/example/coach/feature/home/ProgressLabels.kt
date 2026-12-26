package com.example.coach.feature.home

import com.example.coach.core.model.Progress
import com.example.coach.core.time.dateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

private const val MINUTES_PER_HOUR = 60

/** Close together at first, so the next one is never far away. */
private val MILESTONES = listOf(1, 5, 10, 25, 50, 75, 100, 150, 200, 300, 400, 500, 750, 1_000)

/** The number of sessions to look forward to, or the one that was just reached. Null beyond the last. */
internal val Progress.milestone: Int? get() = MILESTONES.firstOrNull { it >= sessions }

internal val Progress.sessionsLabel: String get() = if (sessions == 1) "1 session done" else "$sessions sessions done"

internal fun Progress.milestoneLabel(): String? = milestone?.let { goal ->
    when {
        goal > sessions -> "${goal - sessions} more to $goal"
        goal == 1 -> "Your first session. Well done!"
        else -> "You reached $goal. Well done!"
    }
}

/** For example "9 h with 2 coaches". */
internal fun Progress.detailsLabel(isCoachView: Boolean): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    val time = listOfNotNull("$hours h".takeIf { hours > 0 }, "$rest min".takeIf { rest > 0 }).joinToString(" ")
    val who = if (isCoachView) "coachee" else "coach"
    return "$time with $people ${if (people == 1) who else who + (if (isCoachView) "s" else "es")}"
}

/** One week isn't a row yet. */
internal fun Progress.weeksLabel(): String? = "$weeksInARow weeks in a row".takeIf { weeksInARow > 1 }

/** What a learner can do to go on, unless their next session is this week anyway. */
internal fun Progress.nudge(nextSessionEpochMs: Long?, nowEpochMs: Long, timeZone: TimeZone): String? {
    val thisWeek = nowEpochMs.dateIn(timeZone).monday()
    val hasOneThisWeek = hadSessionThisWeek || nextSessionEpochMs?.dateIn(timeZone)?.monday() == thisWeek
    return "Have a session by Sunday to make it ${weeksInARow + 1} weeks in a row.".takeIf { weeksInARow > 0 && !hasOneThisWeek }
}

private fun LocalDate.monday(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
