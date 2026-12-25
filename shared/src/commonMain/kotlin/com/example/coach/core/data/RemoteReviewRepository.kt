package com.example.coach.core.data

import com.example.coach.core.model.Review
import com.example.coach.core.network.MyReviewResponse
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.SubmitReviewRequestBody
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class RemoteReviewRepository(private val client: HttpClient) : ReviewRepository {

    /** 🔒 */
    override suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String): Review =
        client.post("/coaches/$coachId/reviews") {
            setBody(SubmitReviewRequestBody(coacheeName, rating, comment))
        }.bodyOrThrow()

    /** 🔒 */
    override suspend fun getMyReview(coachId: String): Review? =
        client.get("/coaches/$coachId/reviews/mine").bodyOrThrow<MyReviewResponse>().review

    /** Public. */
    override suspend fun getReviewsForCoach(coachId: String): List<Review> =
        client.get("/coaches/$coachId/reviews") { parameter("limit", 100) }
            .bodyOrThrow<PagedResponse<Review>>().items
}
