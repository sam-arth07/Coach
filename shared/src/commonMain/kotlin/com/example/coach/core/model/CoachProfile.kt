package com.example.coach.core.model

import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.Serializable

enum class ProfileSection {
    PHOTOS,
    BIO,
    CATEGORIES,
    EXPERIENCE,
    PRICING,
    AVAILABILITY,
    PACKAGES,
    SESSION_DAYS,
    DELIVERY_MODE
}

data class ChecklistItem(
    val section: ProfileSection?,
    val label: String,
    val done: Boolean
)

/** Whether coachees can find a coach. */
enum class ListingStatus {
    LISTED,

    /** Ready to be listed, but not accepting new coachees. */
    PAUSED,

    /** Something in [CoachProfile.missingForListing] is not filled in yet. */
    INCOMPLETE
}

/**
 * The signed-in coach's own profile. Photo is considered done because the
 * onboarding selfie was captured before this screen is reachable.
 */
@Serializable
data class CoachProfile(
    val name: String = "Coach",
    val photoDone: Boolean = true,
    // Opaque ProfileImageRepository ref for the onboarding selfie; null until uploaded.
    val photoRef: String? = null,
    // Portfolio photo refs shown as the hero carousel on the coachee-side detail page.
    val galleryRefs: List<String> = emptyList(),
    val bio: String = "",
    val categoryIds: List<String> = emptyList(),
    val subcategory: String? = null,
    // Required (alongside pricePerSession) for GET /coaches marketplace visibility —
    // see docs/backend-integration-handoff.md "CoachProfile field gap".
    val deliveryMode: DeliveryMode? = null,
    val location: String = "",
    val experienceYears: Int? = null,
    val pricePerSession: Int? = null,
    val availabilitySet: Boolean = false,
    val packages: List<SessionPackage> = emptyList(),
    val sessionDays: List<@Serializable(with = DayOfWeekSerializer::class) DayOfWeek> = emptyList(),
    val audienceTypes: List<AudienceType> = emptyList(),
    val batchTypes: List<BatchType> = emptyList(),
    val certifications: List<Certification> = emptyList(),
    // Admin/manually set for now — see docs/prd-coach-visibility.md; not editable
    // from EditCoachProfileScreen, no self-serve "verify yourself" button.
    val verificationStatus: VerificationStatus = VerificationStatus.NONE
) {
    fun checklist(): List<ChecklistItem> = listOf(
        ChecklistItem(section = null, label = "Profile photo", done = photoDone),
        ChecklistItem(ProfileSection.PHOTOS, "Add portfolio photos", galleryRefs.isNotEmpty()),
        ChecklistItem(ProfileSection.BIO, "Write your bio", bio.isNotBlank()),
        ChecklistItem(ProfileSection.CATEGORIES, "Pick what you teach", categoryIds.isNotEmpty()),
        ChecklistItem(ProfileSection.EXPERIENCE, "Add your experience", experienceYears != null),
        ChecklistItem(ProfileSection.PRICING, "Set your price per session", pricePerSession != null),
        ChecklistItem(ProfileSection.DELIVERY_MODE, "Set how you deliver sessions", deliveryMode != null),
        ChecklistItem(ProfileSection.AVAILABILITY, "Set your availability", availabilitySet),
        ChecklistItem(ProfileSection.PACKAGES, "Set your packages", packages.isNotEmpty()),
        ChecklistItem(ProfileSection.SESSION_DAYS, "Set your session hours", sessionDays.isNotEmpty())
    )

    /** What the backend needs before it puts a coach in lists and search, by its own rule. */
    val missingForListing: List<ProfileSection>
        get() = listOfNotNull(
            ProfileSection.PRICING.takeIf { pricePerSession == null },
            ProfileSection.DELIVERY_MODE.takeIf { deliveryMode == null }
        )

    val listingStatus: ListingStatus
        get() = when {
            missingForListing.isNotEmpty() -> ListingStatus.INCOMPLETE
            !availabilitySet -> ListingStatus.PAUSED
            else -> ListingStatus.LISTED
        }

    /** Whether a coachee who finds the coach can also book them. */
    val isBookable: Boolean
        get() = listingStatus == ListingStatus.LISTED && sessionDays.isNotEmpty()

    /**
     * What is still open, in the order to go through it: first what keeps the coach out of the lists. Taking
     * coachees and the hours for them come last, once there is something to show them.
     */
    val setupSteps: List<ProfileSection>
        get() {
            val open = checklist().filter { !it.done }.mapNotNull { it.section }
            val last = listOf(ProfileSection.AVAILABILITY, ProfileSection.SESSION_DAYS)
            return missingForListing + (open - missingForListing.toSet() - last.toSet()) + last.filter { it in open }
        }

    /** What to fill in next. Being paused is a choice, not a gap. */
    val nextStep: ChecklistItem?
        get() = setupSteps.firstOrNull { it != ProfileSection.AVAILABILITY }?.let { next ->
            checklist().first { it.section == next }
        }

    val completionPercent: Int
        get() {
            val items = checklist()
            return items.count { it.done } * 100 / items.size
        }

    val isComplete: Boolean
        get() = completionPercent == 100
}
