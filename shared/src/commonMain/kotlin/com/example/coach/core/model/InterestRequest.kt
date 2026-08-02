package com.example.coach.core.model

import kotlinx.serialization.Serializable

/**
 * A coachee's lead sent to a coach ("Send Interest"). [consentGiven] records
 * the explicit contact-sharing authorization checkbox at submit time.
 */
@Serializable
data class InterestRequest(
    val id: String,
    val coachId: String,
    val serviceName: String,
    val message: String,
    val consentGiven: Boolean,
    val createdAtEpochMs: Long
)
