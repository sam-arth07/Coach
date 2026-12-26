package com.example.coach.core.link

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppLinksTest {
    private val id = "0b0c6a1e-6a0f-4a55-9f0e-3f1f5b9f2a11"

    @Test
    fun onlyALinkToACoachIsOpened() {
        assertEquals(id, coachIdIn("coachapp://coach/$id"))
        assertNull(coachIdIn("coachapp://coach/$id/../me"))
        assertNull(coachIdIn("coachapp://coach/me"))
        assertNull(coachIdIn("https://example.com/$id"))
    }
}
