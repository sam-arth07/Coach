package com.example.coach.core.data

import com.example.coach.core.model.Review
import kotlin.time.Clock
import kotlinx.coroutines.delay

/**
 * In-memory reviews. Mock limitation: submitting a review does NOT
 * recompute the coach's aggregate [com.example.coach.core.model.Coach.rating] —
 * those stay as static seed values until a real backend owns the aggregate.
 */
class MockReviewRepository : ReviewRepository {

    private val reviews = mutableListOf(
        Review("r1", coachId = "c1", coacheeName = "Ishaan", rating = 5, comment = "Patient teacher, great song-first approach.", createdAtEpochMs = 0L),
        Review("r2", coachId = "c4", coacheeName = "Divya", rating = 4, comment = "Sessions are calm and well structured.", createdAtEpochMs = 0L)
    )
    private var nextId = 10

    override suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String): Review {
        delay(400)
        val review = Review(
            id = "r${nextId++}",
            coachId = coachId,
            coacheeName = coacheeName,
            rating = rating.coerceIn(1, 5),
            comment = comment,
            createdAtEpochMs = Clock.System.now().toEpochMilliseconds()
        )
        reviews.removeAll { it.coachId == coachId && it.coacheeName == coacheeName }
        reviews += review
        return review
    }

    override suspend fun getMyReview(coachId: String): Review? {
        delay(200)
        return reviews.find { it.coachId == coachId && it.coacheeName == MockQueriesRepository.SELF_COACHEE_NAME }
    }

    override suspend fun getReviewsForCoach(coachId: String): List<Review> {
        delay(300)
        return reviews.filter { it.coachId == coachId }
    }

    override suspend fun reply(review: Review, text: String) {
        delay(300)
        val index = reviews.indexOfFirst { it.id == review.id }
        if (index >= 0) reviews[index] = reviews[index].copy(reply = text.ifEmpty { null })
    }
}
