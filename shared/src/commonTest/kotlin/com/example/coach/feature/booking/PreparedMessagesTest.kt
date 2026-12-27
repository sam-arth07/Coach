package com.example.coach.feature.booking

import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.Learner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class PreparedMessagesTest {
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

    @Test
    fun eitherSideCanSayThatTheyAreLateAroundTheStart() {
        val ahead = booking("b1").copy(coachName = "Priya Rao", coacheeName = "Ravi Kumar")
        val toCoach = "Hi Priya! I'm running about 10 minutes late for our session, sorry about that."
        assertEquals(toCoach, ahead.runningLate(isCoachView = false))
        assertEquals("Hi Ravi!", ahead.runningLate(isCoachView = true).take(8))

        fun minutesFromStart(minutes: Int) = ahead.startsAtEpochMs + minutes * 60_000L
        assertFalse(ahead.canSayLate(minutesFromStart(-61)))
        assertTrue(ahead.canSayLate(minutesFromStart(-60)))
        assertTrue(ahead.canSayLate(minutesFromStart(15)))
        assertFalse(ahead.canSayLate(minutesFromStart(16)))
        assertFalse(ahead.copy(upcoming = false).canSayLate(minutesFromStart(0)))
    }

    @Test
    fun aCoachWelcomesSomeoneNewBeforeTheyMeet() {
        val ahead = booking("b1").copy(coacheeName = "Ravi Kumar", note = "")
        val hello = "Hi Ravi! Thanks for booking, I'm looking forward to our first session."
        assertEquals("$hello What would you most like to work on?", ahead.welcome(goal = ""))
        assertEquals(hello, ahead.welcome(goal = "Run 10 km"))
        assertEquals(hello, ahead.copy(note = "My back hurts").welcome(goal = ""))

        val state = SessionDetailContract.State(isCoachView = true, booking = ahead, learner = Learner())
        assertTrue(state.canWelcome)
        assertFalse(state.copy(learner = null).canWelcome)
        assertFalse(state.copy(learner = Learner(sessionsDone = 1)).canWelcome)
        assertFalse(state.copy(isCoachView = false).canWelcome)
        assertFalse(state.copy(booking = ahead.copy(status = BookingStatus.CANCELLED)).canWelcome)
    }
}
