package com.example.coach.feature.booking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.TimeZone

class PaymentReminderTest {
    @Test
    fun saysWhichSessionAndHowMuch() {
        // 2026-12-28 in India.
        val session = booking("b1", 1_798_425_000_000L, upcoming = false).copy(coacheeName = "Ravi Kumar", price = 1200)
        val india = TimeZone.of("Asia/Kolkata")

        assertEquals(
            "Hi Ravi! I haven't got the ₹1,200 for our session on Mon 28 Dec yet. Could you send it when you have a moment?",
            session.paymentReminder(india)
        )
        assertEquals("Hi! I haven't", session.copy(coacheeName = "").paymentReminder(india).take(13))
    }
}
