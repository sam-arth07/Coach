package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MINUTE_MS = 60_000L
private const val START_MS = 600 * MINUTE_MS

class WayThereTest {

    private val online = Booking(
        id = "b1",
        threadId = "t1",
        coachId = "c1",
        coachName = "Priya",
        coacheeName = "Ravi",
        startsAtEpochMs = START_MS,
        endsAtEpochMs = START_MS + 60 * MINUTE_MS,
        deliveryMode = DeliveryMode.REMOTE,
        price = 800,
        status = BookingStatus.CONFIRMED,
        upcoming = true,
        meetingLink = "https://meet.google.com/abc-defg-hij"
    )
    private val inPerson = online.copy(deliveryMode = DeliveryMode.IN_PERSON, meetingLink = "", address = "12 MG Road")

    @Test
    fun bothJoinOnlineButOnlyTheLearnerNeedsDirections() {
        assertEquals(online.meetingLink, online.wayThere(isCoachView = true, START_MS)?.link)
        assertEquals("Join online", online.wayThere(isCoachView = false, START_MS)?.action)
        assertEquals("Get directions", inPerson.wayThere(isCoachView = false, START_MS)?.action)
        assertNull(inPerson.wayThere(isCoachView = true, START_MS))
    }

    @Test
    fun nothingToOpenWithoutAPlaceOrASession() {
        assertNull(online.copy(meetingLink = "").wayThere(false, START_MS))
        assertNull(online.copy(meetingLink = "javascript:alert(1)").wayThere(false, START_MS))
        assertNull(inPerson.copy(address = "").wayThere(false, START_MS))
        assertNull(online.copy(upcoming = false).wayThere(false, START_MS))
        assertNull(online.copy(accountDeleted = true).wayThere(false, START_MS))
        // It was still ahead when it was loaded.
        assertNull(online.wayThere(false, online.endsAtEpochMs))
        assertNull(inPerson.wayThere(false, inPerson.endsAtEpochMs))
    }

    @Test
    fun theCoachHearsOfTheFirstSessionNobodyCanGetTo() {
        val noLink = online.copy(id = "b2", meetingLink = "")
        val noAddress = inPerson.copy(id = "b3", address = " ")
        assertNull(listOf(online, inPerson, noLink.copy(upcoming = false), noLink.copy(accountDeleted = true)).firstWithoutPlace())
        assertEquals("b2", listOf(online, noLink, noAddress).firstWithoutPlace()?.id)
        assertTrue(noAddress.lacksAddress)
        assertFalse(noAddress.lacksLink)
    }

    @Test
    fun theWayIsOfferedLongerBeforeASessionInPerson() {
        assertFalse(online.isNear(START_MS - 31 * MINUTE_MS))
        assertTrue(online.isNear(START_MS - 30 * MINUTE_MS))
        assertTrue(online.isNear(START_MS + 10 * MINUTE_MS))
        assertFalse(inPerson.isNear(START_MS - 181 * MINUTE_MS))
        assertTrue(inPerson.isNear(START_MS - 180 * MINUTE_MS))
    }
}
