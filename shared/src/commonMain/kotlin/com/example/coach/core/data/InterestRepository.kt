package com.example.coach.core.data

import com.example.coach.core.model.InterestRequest

/**
 * Write side of the "Send Interest" lead flow. Backed by
 * [MockInterestRepository] until a real API exists.
 */
interface InterestRepository {
    /** Repeating a [requestId] does not send the interest again; see [RequestIds]. */
    suspend fun submit(
        coachId: String,
        coachName: String,
        serviceName: String,
        message: String,
        consent: Boolean,
        requestId: String
    ): InterestRequest
}
