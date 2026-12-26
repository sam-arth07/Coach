package com.example.coach.feature.home

import com.example.coach.core.model.Progress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class ProgressLabelsTest {
    private val india = TimeZone.of("Asia/Kolkata")

    private fun at(time: String) = Instant.parse("$time+05:30").toEpochMilliseconds()

    @Test
    fun aReachedMilestoneIsCelebratedUntilTheNextSession() {
        assertEquals("Your first session. Well done!", Progress(sessions = 1).milestoneLabel())
        assertEquals("3 more to 5", Progress(sessions = 2).milestoneLabel())
        assertEquals("You reached 5. Well done!", Progress(sessions = 5).milestoneLabel())
        assertEquals("4 more to 10", Progress(sessions = 6).milestoneLabel())
        assertNull(Progress(sessions = 1_001).milestoneLabel())
    }

    @Test
    fun theDetailsFitTheNumbersAndTheSide() {
        assertEquals("45 min with 1 coach", Progress(minutes = 45, people = 1).detailsLabel(isCoachView = false))
        assertEquals("9 h with 2 coaches", Progress(minutes = 540, people = 2).detailsLabel(isCoachView = false))
        assertEquals("1 h 30 min with 1 coachee", Progress(minutes = 90, people = 1).detailsLabel(isCoachView = true))
        assertEquals("2 h with 2 coachees", Progress(minutes = 120, people = 2).detailsLabel(isCoachView = true))
    }

    @Test
    fun oneWeekIsNotARow() {
        assertNull(Progress(weeksInARow = 1).weeksLabel())
        assertEquals("2 weeks in a row", Progress(weeksInARow = 2).weeksLabel())
    }

    @Test
    fun aLearnerIsAskedToGoOnOnlyWhileThisWeekHasNoSession() {
        val progress = Progress(sessions = 3, weeksInARow = 3)
        val saturday = at("2026-12-26T10:00:00")
        val hint = "Have a session by Sunday to make it 4 weeks in a row."

        assertEquals(hint, progress.nudge(null, saturday, india))
        // The night before Monday is still this week, the morning after isn't.
        assertNull(progress.nudge(at("2026-12-27T23:30:00"), saturday, india))
        assertEquals(hint, progress.nudge(at("2026-12-28T07:00:00"), saturday, india))

        assertNull(progress.copy(hadSessionThisWeek = true).nudge(null, saturday, india))
        assertNull(progress.copy(weeksInARow = 0).nudge(null, saturday, india))
    }
}
