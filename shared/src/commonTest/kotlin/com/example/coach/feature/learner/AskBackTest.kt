package com.example.coach.feature.learner

import com.example.coach.core.model.ListedLearner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val DAY_MS = 24 * 60 * 60_000L
private const val NOW_MS = 100 * DAY_MS

class AskBackTest {
    private val learner = ListedLearner("t1", "Ravi Kumar", sessionsDone = 3, lastSessionAtEpochMs = NOW_MS - 14 * DAY_MS)

    @Test
    fun onlySomeoneWhoStoppedComingIsAway() {
        assertTrue(learner.isAway(NOW_MS))
        assertFalse(learner.isAway(NOW_MS - 1))
        assertFalse(learner.copy(nextSessionAtEpochMs = NOW_MS + DAY_MS).isAway(NOW_MS))
        assertFalse(learner.copy(lastSessionAtEpochMs = null).isAway(NOW_MS))
        assertFalse(learner.copy(accountDeleted = true).isAway(NOW_MS))
    }

    @Test
    fun theMessageUsesTheirFirstName() {
        val rest = " It's been a while since our last session. Would you like to book another one?"
        assertEquals("Hi Ravi!$rest", learner.askBack())
        assertEquals("Hi!$rest", learner.copy(name = " ").askBack())
    }
}
