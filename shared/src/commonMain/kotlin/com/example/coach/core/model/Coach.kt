package com.example.coach.core.model

import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.Serializable

@Serializable
enum class DeliveryMode {
    REMOTE,
    IN_PERSON,
    BOTH
}

@Serializable
data class Coach(
    val id: String,
    val name: String,
    val photoUrl: String? = null,
    val photoGallery: List<String> = emptyList(),
    val categoryIds: List<String>,
    val subcategory: String? = null,
    val deliveryMode: DeliveryMode,
    val pricePerSession: Int,
    val experienceYears: Int,
    val bio: String,
    val isNew: Boolean = false,
    // null means "not yet rated" — UI renders a fixed-width placeholder, never hides the row
    val rating: Double? = null,
    val ratingCount: Int = 0,
    val location: String = "Nearby",
    val audienceTypes: List<AudienceType> = listOf(AudienceType.ADULTS),
    val batchTypes: List<BatchType> = listOf(BatchType.GROUP),
    val sessionDays: List<@Serializable(with = DayOfWeekSerializer::class) DayOfWeek> = emptyList(),
    val packages: List<SessionPackage> = emptyList(),
    val interestedCount: Int = 0,
    /** Booked sessions that took place, and with how many different people. */
    val sessionsDone: Int = 0,
    val peopleCoached: Int = 0,
    val certifications: List<Certification> = emptyList(),
    val verificationStatus: VerificationStatus = VerificationStatus.NONE,
    val responsiveTier: ResponsiveTier = ResponsiveTier.STANDARD,
    // False once the coach paused new coachees. Lists and search leave them out.
    val acceptingRequests: Boolean = true
)
