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
    data object Home: Routes
}