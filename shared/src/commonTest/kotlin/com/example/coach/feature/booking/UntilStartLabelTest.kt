package com.example.coach.feature.booking

import com.example.coach.core.time.untilStartLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.TimeZone

private const val MINUTE_MS = 60_000L

class UntilStartLabelTest {
    // Midnight that starts Fri 1 Jan 2100, plus 17 hours.
    private val start = FUTURE_MS + 17 * HOUR_MS

    private fun label(beforeStart: Long) = booking("b1", start).untilStartLabel(start - beforeStart, TimeZone.UTC)

    @Test
    fun saysHowLongItIsOnceItIsClose() {
        assertEquals("Happening now", label(-MINUTE_MS))
        assertEquals("Happening now", label(0))
        assertEquals("In 1 minute", label(1))
        assertEquals("In 25 minutes", label(25 * MINUTE_MS))
        assertEquals("Today, 5:00 PM", label(60 * MINUTE_MS))
    }

    @Test
    fun saysTheDayBeforeThat() {
        assertEquals("Today, 5:00 PM", label(17 * HOUR_MS))
        assertEquals("Tomorrow, 5:00 PM", label(18 * HOUR_MS))
        assertEquals("Fri 1 Jan, 5:00 PM", label(42 * HOUR_MS))
    }
}
