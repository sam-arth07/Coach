package com.example.coach.core.data

import com.example.coach.core.model.InterestRequest

/**
 * Write side of the "Send Interest" lead flow. Backed by
 * [MockInterestRepository] until a real API exists.
 */
interface InterestRepository {
    suspend fun submit(
        coachId: String,
        coachName: String,
        serviceName: String,
        message: String,
        consent: Boolean
    ): InterestRequest
}
