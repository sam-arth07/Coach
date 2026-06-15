package com.example.coach.di

import com.example.coach.feature.home.viewmodel.HomeScreenViewModel
import com.example.coach.feature.onboarding.LandingViewModel
import com.example.coach.feature.onboarding.MobileVerificationViewModel
import com.example.coach.feature.onboarding.SelfieCaptureViewModel
import com.example.coach.feature.onboarding.VerificationSuccessViewModel
import com.example.coach.feature.onboarding.VerifyOtpViewModel
import com.example.coach.feature.onboarding.WelcomeViewModel
import com.example.coach.navigation.NavViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {

    viewModelOf(::NavViewModel)
    viewModelOf(::LandingViewModel)
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::MobileVerificationViewModel)
    viewModelOf(::VerifyOtpViewModel)
    viewModelOf(::VerificationSuccessViewModel)
    viewModelOf(::SelfieCaptureViewModel)
    viewModelOf(::HomeScreenViewModel)
}