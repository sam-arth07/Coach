package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.Review
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoachRecordTest {
    private val coach =
        Coach(
            id = "c1",
            name = "Asha",
            categoryIds = emptyList(),
            deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 500,
            experienceYears = 1,
            bio = ""
        )

    private fun review(id: String, comment: String) = Review(id, "c1", "Ravi", 5, comment, 0)

    @Test
    fun saysHowManySessionsTookPlace() {
        assertNull(coach.recordLabel())
        assertEquals("1 session with 1 person", coach.copy(sessionsDone = 1, peopleCoached = 1).recordLabel())
        assertEquals("12 sessions with 5 people", coach.copy(sessionsDone = 12, peopleCoached = 5).recordLabel())
    }

    @Test
    fun aFewReviewsAreShownFirst() {
        val reviews = listOf(review("1", ""), review("2", "Good"), review("3", ""), review("4", "Patient"), review("5", "Clear"))
        val state = CoachDetailContract.State(reviews = reviews)

        assertEquals(listOf("2", "4", "5"), state.shownReviews.map { it.id })
        assertEquals(listOf("2", "4", "5", "1", "3"), state.copy(areAllReviewsShown = true).shownReviews.map { it.id })
        // One brings them here to read the coach's answer to their own.
        assertEquals(listOf("3", "2", "4"), state.copy(myReview = reviews[2]).shownReviews.map { it.id })
    }

    @Test
    fun theNewestCopyOfTheirOwnReviewIsShown() {
        val old = review("1", "Good")
        val answered = review("1", "Very good")
        val state = CoachDetailContract.State(reviews = listOf(old), myReview = old)
        assertEquals(listOf(answered), state.withReviews(listOf(answered)).shownReviews)
        // The list couldn't be loaded again, but their own review could.
        assertEquals(listOf(answered), state.copy(myReview = answered).shownReviews)
    }
}
