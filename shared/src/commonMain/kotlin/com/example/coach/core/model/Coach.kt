package com.example.coach.core.model

enum class DeliveryMode {
    REMOTE,
    IN_PERSON,
    BOTH
}

data class Coach(
    val id: String,
    val name: String,
    val photoUrl: String? = null,
    val categoryIds: List<String>,
    val subcategory: String? = null,
    val deliveryMode: DeliveryMode,
    val pricePerSession: Int,
    val experienceYears: Int,
    val bio: String,
    val isNew: Boolean = false
)
