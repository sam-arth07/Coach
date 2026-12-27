package com.example.coach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class PartOfWeekTest {

    private val india = TimeZone.of("Asia/Kolkata")

    private fun at(dateTime: String) =
        PartOfWeek.of(LocalDateTime.parse(dateTime).toInstant(india).toEpochMilliseconds(), india)

    @Test
    fun aTimeBelongsToOnePartOfTheWeek() {
        assertEquals(PartOfWeek.WEEKDAY_MORNING, at("2026-12-25T11:59"))
        assertEquals(PartOfWeek.WEEKDAY_AFTERNOON, at("2026-12-25T12:00"))
        assertEquals(PartOfWeek.WEEKDAY_EVENING, at("2026-12-25T17:00"))
        assertEquals(PartOfWeek.WEEKEND_MORNING, at("2026-12-26T05:00"))
        assertNull(at("2026-12-26T04:59"))
        assertEquals(PartOfWeek.WEEKEND_AFTERNOON, at("2026-12-27T16:59"))
        assertEquals(PartOfWeek.WEEKEND_EVENING, at("2026-12-27T23:00"))
    }
}
