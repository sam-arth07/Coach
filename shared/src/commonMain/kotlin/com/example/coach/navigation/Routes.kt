package com.example.coach.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes: NavKey {
    @Serializable
    data object Landing: Routes
    @Serializable
    data object Welcome: Routes
    @Serializable
    data object MobileVerification: Routes
    @Serializable
    data class VerifyOtp(val phoneNumber: String): Routes
    @Serializable
    data object VerificationSuccess: Routes
    @Serializable
    data object SelfieCapture: Routes
    @Serializable
    data object CoacheeHome: Routes
    @Serializable
    data object CoachHome: Routes
    @Serializable
    data class CoachList(val categoryId: String): Routes
    @Serializable
    data class CoachDetail(val coachId: String): Routes
    // section is ProfileSection.name; kept as String so the route stays @Serializable-simple
    @Serializable
    data class EditCoachProfile(val section: String? = null): Routes
    @Serializable
    data object ComponentGallery: Routes
}
