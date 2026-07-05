package com.example.coach.feature.queries

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Unit tests for [formatTimestamp].
 *
 * All tests run against [TimeZone.UTC] so results are deterministic regardless
 * of the device or CI machine locale.
 *
 * Reference anchor: `nowMs = 1718359200000L` = 2024-06-14 10:00:00 UTC
 */
class TimestampFormatTest {

    private val tz = TimeZone.UTC

    /**
     * 2024-06-14 10:00:00 UTC — reference "now" used in all tests below.
     */
    private val nowMs = 1718359200000L

    @Test
    fun sameDayFormatsAsTodayWithTime() {
        // 2024-06-12 09:45:00 UTC (nowMs minus 15 minutes)
        val sameDayMs = nowMs - 15 * 60 * 1000L
        assertEquals("Today, 9:45 AM", formatTimestamp(sameDayMs, nowMs, tz))
    }

    @Test
    fun yesterdayFormatsAsYesterday() {
        // 2024-06-11 10:00:00 UTC (nowMs minus 24 hours; same time, previous calendar day)
        val yesterdayMs = nowMs - 86_400_000L
        assertEquals("Yesterday", formatTimestamp(yesterdayMs, nowMs, tz))
    }

    @Test
    fun twoDaysAgoFormatsAsDayMonth() {
        // 2024-06-12 10:00:00 UTC (nowMs minus 48 hours)
        val olderMs = nowMs - 2 * 86_400_000L
        assertEquals("12 Jun", formatTimestamp(olderMs, nowMs, tz))
    }

    @Test
    fun midnightHourFormatsAsTwelveAmNotZero() {
        // 2024-06-12 00:30:00 UTC (nowMs minus 9h30m)
        val midnightMs = nowMs - 9 * 3_600_000L - 30 * 60_000L
        assertEquals("Today, 12:30 AM", formatTimestamp(midnightMs, nowMs, tz))
    }

    @Test
    fun noonFormatsAsTwelvePm() {
        // "now" is end of same day so noon is still today
        val endOfDayMs = 1718323200000L + 23 * 3_600_000L // 2024-06-12 23:00:00 UTC
        val noonMs = 1718323200000L + 12 * 3_600_000L     // 2024-06-12 12:00:00 UTC
        assertEquals("Today, 12:00 PM", formatTimestamp(noonMs, endOfDayMs, tz))
    }

    @Test
    fun minuteIsPaddedToTwoDigits() {
        // 2024-06-12 09:05:00 UTC (nowMs minus 55 minutes)
        val fiveMinutePastMs = nowMs - 55 * 60_000L
        assertEquals("Today, 9:05 AM", formatTimestamp(fiveMinutePastMs, nowMs, tz))
    }

    @Test
    fun differentMonthFormatsCorrectly() {
        // 2024-05-03 10:00:00 UTC — 42 days before our anchor
        val mayMs = nowMs - 42 * 86_400_000L
        assertEquals("3 May", formatTimestamp(mayMs, nowMs, tz))
    }
}
