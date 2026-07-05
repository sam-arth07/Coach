package com.example.coach.core.data

import com.example.coach.core.model.Review

/**
 * Ratings & reviews for coaches. Backed by [MockReviewRepository] until a
 * real API exists.
 */
interface ReviewRepository {
    suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String): Review
    suspend fun getReviewsForCoach(coachId: String): List<Review>
}
