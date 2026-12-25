package com.example.coach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek

class CoachProfileTest {

    private val completeProfile = CoachProfile(
        photoDone = true,
        galleryRefs = listOf("portfolio1"),
        bio = "Experienced coach",
        categoryIds = listOf("music"),
        deliveryMode = DeliveryMode.REMOTE,
        experienceYears = 5,
        pricePerSession = 500,
        availabilitySet = true,
        packages = listOf(SessionPackage("Starter", 500, 5000)),
        sessionDays = listOf(DayOfWeek.MONDAY),
        audienceTypes = listOf(AudienceType.ADULTS),
        batchTypes = listOf(BatchType.GROUP)
    )

    @Test
    fun checklistHasTenItems() {
        assertEquals(10, CoachProfile().checklist().size)
    }

    @Test
    fun freshProfileOnlyPhotoDone() {
        val checklist = CoachProfile().checklist()
        assertEquals(1, checklist.count { it.done })
        assertTrue(checklist.first { it.section == null }.done)
    }

    @Test
    fun packagesAndSessionDaysDriveTheirChecklistItems() {
        val profile = CoachProfile(
            packages = listOf(SessionPackage("Starter", 500, 5000)),
            sessionDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        val checklist = profile.checklist()
        assertTrue(checklist.first { it.section == ProfileSection.PACKAGES }.done)
        assertTrue(checklist.first { it.section == ProfileSection.SESSION_DAYS }.done)
    }

    @Test
    fun completionPercentReflectsAllItems() {
        assertEquals(100, completeProfile.completionPercent)
        assertTrue(completeProfile.isComplete)

        val withoutPackages = completeProfile.copy(packages = emptyList())
        assertEquals(90, withoutPackages.completionPercent) // 9/10 truncated
        assertFalse(withoutPackages.isComplete)
    }

    @Test
    fun listingNeedsAPriceAndADeliveryModeAndFollowsTheAvailabilitySwitch() {
        assertEquals(listOf(ProfileSection.PRICING, ProfileSection.DELIVERY_MODE), CoachProfile().missingForListing)
        assertEquals(ListingStatus.INCOMPLETE, completeProfile.copy(deliveryMode = null).listingStatus)

        val almostEmpty = CoachProfile(pricePerSession = 500, deliveryMode = DeliveryMode.REMOTE)
        assertEquals(ListingStatus.PAUSED, almostEmpty.listingStatus)
        assertEquals(ListingStatus.LISTED, almostEmpty.copy(availabilitySet = true).listingStatus)
    }
}
