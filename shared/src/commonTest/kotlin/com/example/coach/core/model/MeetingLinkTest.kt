package com.example.coach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MeetingLinkTest {
    @Test
    fun findsTheLinkInWhatWasPasted() {
        val meet = "https://meet.google.com/abc-defg-hij"
        assertEquals(meet, meetingLinkIn(" meet.google.com/abc-defg-hij "))
        assertEquals(meet, meetingLinkIn("To join the video meeting, click this link: $meet\nOr dial +1 2 3"))
        assertEquals(meet, meetingLinkIn("http://meet.google.com/abc-defg-hij"))
        assertEquals(meet, meetingLinkIn("My room ($meet)."))
        assertEquals("", meetingLinkIn("  "))
    }

    @Test
    fun onlyAWebAddressCanBeJoined() {
        assertTrue(isMeetingLink("https://us02web.zoom.us/j/123?pwd=a.b"))
        assertTrue(isMeetingLink("https://meet.example"))
        listOf("", "https://", "https://room", "https://my room.com", "https://me@evil.example/", "tel:123").forEach {
            assertFalse(isMeetingLink(it), it)
        }
    }
}
