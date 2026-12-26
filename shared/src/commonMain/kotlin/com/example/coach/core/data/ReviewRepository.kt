package com.example.coach.core.data

import com.example.coach.core.model.Review

/**
 * Ratings & reviews for coaches. Backed by [MockReviewRepository] until a
 * real API exists.
 */
interface ReviewRepository {
    /** A learner has one review per coach, so this replaces the one from [getMyReview]. */
    suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String): Review

    /** Null when the signed-in learner has not reviewed this coach. */
    suspend fun getMyReview(coachId: String): Review?
    suspend fun getReviewsForCoach(coachId: String): List<Review>

    /** The signed-in coach's answer to a [review] they received. An empty [text] takes it back. */
    suspend fun reply(review: Review, text: String)
}
