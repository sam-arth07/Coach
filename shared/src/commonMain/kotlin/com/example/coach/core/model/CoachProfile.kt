package com.example.coach.core.model

enum class ProfileSection {
    BIO,
    CATEGORIES,
    EXPERIENCE,
    PRICING,
    AVAILABILITY
}

data class ChecklistItem(
    val section: ProfileSection?,
    val label: String,
    val done: Boolean
)

/**
 * The signed-in coach's own profile. Photo is considered done because the
 * onboarding selfie was captured before this screen is reachable.
 */
data class CoachProfile(
    val name: String = "Coach",
    val photoDone: Boolean = true,
    val bio: String = "",
    val categoryIds: List<String> = emptyList(),
    val experienceYears: Int? = null,
    val pricePerSession: Int? = null,
    val availabilitySet: Boolean = false
) {
    fun checklist(): List<ChecklistItem> = listOf(
        ChecklistItem(section = null, label = "Profile photo", done = photoDone),
        ChecklistItem(ProfileSection.BIO, "Write your bio", bio.isNotBlank()),
        ChecklistItem(ProfileSection.CATEGORIES, "Pick what you teach", categoryIds.isNotEmpty()),
        ChecklistItem(ProfileSection.EXPERIENCE, "Add your experience", experienceYears != null),
        ChecklistItem(ProfileSection.PRICING, "Set your price per session", pricePerSession != null),
        ChecklistItem(ProfileSection.AVAILABILITY, "Set your availability", availabilitySet)
    )

    val completionPercent: Int
        get() {
            val items = checklist()
            return items.count { it.done } * 100 / items.size
        }

    val isComplete: Boolean
        get() = completionPercent == 100
}
