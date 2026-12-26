package com.example.coach.core.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.TimeZone

class NextFreeLabelTest {
    private val india = TimeZone.of("Asia/Kolkata")

    /** Mon 2026-12-28 08:00 in India. */
    private val eight = 1_798_425_000_000L
    private val hour = 3_600_000L

    private fun label(startsAt: Long?) = nextFreeLabel(startsAt, nowEpochMs = eight, timeZone = india)

    @Test
    fun namesTheDayInTheZoneOfThePhone() {
        assertEquals("Free today, 11 PM", label(eight + 15 * hour))
        assertEquals("Free tomorrow, 12 AM", label(eight + 16 * hour))
        assertEquals("Free Wed 30, 8 AM", label(eight + 48 * hour))
        assertEquals("Free Wed 30, 8:30 AM", label(eight + 48 * hour + hour / 2))
    }

    @Test
    fun saysNothingWithoutATimeThatIsStillToCome() {
        assertNull(label(null))
        assertNull(label(eight))
    }
}
