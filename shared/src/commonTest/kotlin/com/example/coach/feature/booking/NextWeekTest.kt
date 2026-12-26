package com.example.coach.feature.booking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class NextWeekTest {
    private val session = "2026-03-23T17:00:00Z"

    private fun nextWeek(session: String, now: String, timeZone: TimeZone = TimeZone.UTC) =
        booking("b1", startsAt = Instant.parse(session).toEpochMilliseconds())
            .sameTimeNextWeek(Instant.parse(now), timeZone)
            ?.let { Instant.fromEpochMilliseconds(it).toString() }

    @Test
    fun isAWeekLater() = assertEquals("2026-03-30T17:00:00Z", nextWeek(session, now = "2026-03-23T18:00:00Z"))

    @Test
    fun skipsWeeksThatAreOver() =
        assertEquals("2026-05-04T17:00:00Z", nextWeek(session, now = "2026-04-27T16:30:00Z"))

    @Test
    fun keepsTheHourWhenTheClocksChange() =
        assertEquals("2026-03-30T16:00:00Z", nextWeek(session, "2026-03-23T18:00:00Z", TimeZone.of("Europe/London")))

    @Test
    fun isLeftOutWhenItCantBeBookedYet() = assertNull(nextWeek(session, now = "2026-03-15T12:00:00Z"))
}
