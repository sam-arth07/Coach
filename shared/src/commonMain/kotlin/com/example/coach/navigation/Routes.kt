package com.example.coach.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes : NavKey {
    /** Shown while the saved session is restored; see SessionState.startStack. */
    @Serializable
    data object Splash : Routes

    @Serializable
    data object Landing : Routes

    @Serializable
    data object Welcome : Routes

    @Serializable
    data object MobileVerification : Routes

    @Serializable
    data class VerifyOtp(val phoneNumber: String) : Routes

    @Serializable
    data object VerificationSuccess : Routes

    @Serializable
    data object SelfieCapture : Routes

    @Serializable
    data object CoacheeHome : Routes

    @Serializable
    data object CoachHome : Routes

    @Serializable
    data object CoachProfile : Routes

    @Serializable
    data object CoacheeProfile : Routes

    // null categoryId means "browse all" (explore entry point)
    @Serializable
    data class CoachList(val categoryId: String? = null) : Routes

    @Serializable
    data class CoachDetail(val coachId: String) : Routes

    @Serializable
    data class SendInterest(val coachId: String) : Routes

    @Serializable
    data object Queries : Routes

    // section is ProfileSection.name; kept as String so the route stays @Serializable-simple
    @Serializable
    data class EditCoachProfile(val section: String? = null) : Routes

    @Serializable
    data object ComponentGallery : Routes
}
