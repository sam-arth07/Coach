package com.example.coach.core.time

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.TimeZone

class SessionTimeTest {
    private val india = TimeZone.of("Asia/Kolkata")

    /** 2026-12-28 08:00 in India. */
    private val eight = 1_798_425_000_000L
    private val hour = 3_600_000L

    @Test
    fun labelsFollowTheTimeZone() {
        assertEquals("Mon 28 Dec, 8:00 AM", eight.startLabel(india))
        assertEquals("Mon 28 Dec, 2:30 AM", eight.startLabel(TimeZone.UTC))
        // The same moment is still Sunday further west.
        assertEquals("Sun 27", eight.dateIn(TimeZone.of("America/New_York")).dayLabel())
    }

    @Test
    fun rangeNamesTheHalfOfTheDayOnceUnlessItChanges() {
        assertEquals("Mon 28 Dec, 8:00 to 9:30 AM", rangeLabel(eight, eight + hour * 3 / 2, india))
        assertEquals("Mon 28 Dec, 11:00 AM to 12:00 PM", rangeLabel(eight + 3 * hour, eight + 4 * hour, india))
    }

    @Test
    fun sessionsAreGroupedByTheDayTheyStartOn() {
        fun session(id: String, startsAt: Long) = Booking(
            id = id,
            threadId = "t",
            coachId = "c",
            coachName = "Asha",
            coacheeName = "Ravi",
            startsAtEpochMs = startsAt,
            endsAtEpochMs = startsAt + hour,
            deliveryMode = DeliveryMode.REMOTE,
            price = 0,
            status = BookingStatus.CONFIRMED,
            upcoming = true
        )

        val sessions = listOf(session("a", eight), session("b", eight + 15 * hour), session("c", eight + 16 * hour))
        val today = eight.dateIn(india)
        assertEquals(
            listOf("Today" to listOf("a", "b"), "Tomorrow" to listOf("c")),
            sessions.byDay(india).map { (day, those) -> day.nearDateLabel(today) to those.map { it.id } }
        )
        assertEquals("Wed 30 Dec", (eight + 48 * hour).dateIn(india).nearDateLabel(today))
    }

    @Test
    fun midnightAndNoonReadAsTwelve() {
        assertEquals("12:00 AM", minuteLabel(0))
        assertEquals("12:30 PM", minuteLabel(12 * 60 + 30))
        assertEquals("12:00 AM", minuteLabel(24 * 60))
    }
}
