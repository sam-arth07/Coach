package com.example.coach.di

import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.session.InMemoryUserSessionRepository
import com.example.coach.core.session.UserSessionRepository
import com.example.coach.feature.coacheehome.CoachDetailViewModel
import com.example.coach.feature.coacheehome.CoachListViewModel
import com.example.coach.feature.coacheehome.CoacheeHomeViewModel
import com.example.coach.feature.coachhome.CoachHomeViewModel
import com.example.coach.feature.coachhome.EditCoachProfileViewModel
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

    single<UserSessionRepository> { InMemoryUserSessionRepository() }
    single<CoachRepository> { MockCoachRepository() }
    single<CoachProfileRepository> { MockCoachProfileRepository() }

    viewModelOf(::NavViewModel)
    viewModelOf(::LandingViewModel)
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::MobileVerificationViewModel)
    viewModelOf(::VerifyOtpViewModel)
    viewModelOf(::VerificationSuccessViewModel)
    viewModelOf(::SelfieCaptureViewModel)
    viewModelOf(::CoacheeHomeViewModel)
    viewModelOf(::CoachListViewModel)
    viewModelOf(::CoachDetailViewModel)
    viewModelOf(::CoachHomeViewModel)
    viewModelOf(::EditCoachProfileViewModel)
}