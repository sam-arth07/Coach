package com.example.coach.core.data

import com.example.coach.core.model.InterestRequest
import kotlin.time.Clock
import kotlinx.coroutines.delay

/**
 * Records the lead and immediately opens a query thread with the coach so
 * the interest shows up end-to-end in the Queries inbox.
 */
class MockInterestRepository(
    private val queriesRepository: QueriesRepository
) : InterestRepository {

    private val submitted = mutableListOf<InterestRequest>()
    private var nextId = 1

    override suspend fun submit(
        coachId: String,
        coachName: String,
        serviceName: String,
        message: String,
        consent: Boolean,
        requestId: String
    ): InterestRequest {
        delay(500)
        val request = InterestRequest(
            id = "i${nextId++}",
            coachId = coachId,
            serviceName = serviceName,
            message = message,
            consentGiven = consent,
            createdAtEpochMs = Clock.System.now().toEpochMilliseconds()
        )
        submitted += request
        queriesRepository.createThread(
            coachId = coachId,
            coachName = coachName,
            coacheeName = MockQueriesRepository.SELF_COACHEE_NAME,
            firstMessage = message
        )
        return request
    }
}
