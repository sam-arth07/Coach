package com.example.coach.core.data

import com.example.coach.core.model.InterestRequest
import com.example.coach.core.network.CreateInterestRequestBody
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/** 🔒. `coachName` is accepted but not persisted server-side — sent anyway per handoff doc, harmless. */
class RemoteInterestRepository(private val client: HttpClient) : InterestRepository {
    override suspend fun submit(
        coachId: String,
        coachName: String,
        serviceName: String,
        message: String,
        consent: Boolean,
        requestId: String
    ): InterestRequest =
        client.post("/interests") {
            setBody(CreateInterestRequestBody(coachId, coachName, serviceName, message, consent, requestId))
        }.bodyOrThrow()
}
