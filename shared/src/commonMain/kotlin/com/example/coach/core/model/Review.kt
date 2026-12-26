package com.example.coach.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Review(
    val id: String,
    val coachId: String,
    val coacheeName: String,
    val rating: Int,
    val comment: String,
    val createdAtEpochMs: Long,
    /** What the coach answered, null if nothing. */
    val reply: String? = null
)
