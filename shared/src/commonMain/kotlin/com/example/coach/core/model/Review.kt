package com.example.coach.core.model

data class Review(
    val id: String,
    val coachId: String,
    val coacheeName: String,
    val rating: Int,
    val comment: String,
    val createdAtEpochMs: Long
)
