package com.example.coach.di

import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.InterestRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.MockProfileImageRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.MockInterestRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.session.InMemoryUserSessionRepository
import com.example.coach.core.session.UserSessionRepository
import com.example.coach.feature.coacheehome.CoachDetailViewModel
import com.example.coach.feature.coacheehome.CoachListViewModel
import com.example.coach.feature.coacheehome.CoacheeHomeViewModel
import com.example.coach.feature.coacheehome.CoacheeProfileViewModel
import com.example.coach.feature.coachhome.CoachHomeViewModel
import com.example.coach.feature.coachhome.CoachProfileViewModel
import com.example.coach.feature.coachhome.EditCoachProfileViewModel
import com.example.coach.feature.onboarding.LandingViewModel
import com.example.coach.feature.queries.QueriesViewModel
import com.example.coach.feature.sendinterest.SendInterestViewModel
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
    single<CoachRepository> { MockCoachRepository(get()) }
    single<CoachProfileRepository> { MockCoachProfileRepository() }
    single<CoacheeProfileRepository> { MockCoacheeProfileRepository() }
    single<ProfileImageRepository> { MockProfileImageRepository() }
    single<QueriesRepository> { MockQueriesRepository() }
    single<InterestRepository> { MockInterestRepository(get()) }
    single<ReviewRepository> { MockReviewRepository() }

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
    viewModelOf(::CoachProfileViewModel)
    viewModelOf(::CoacheeProfileViewModel)
    viewModelOf(::EditCoachProfileViewModel)
    viewModelOf(::SendInterestViewModel)
    viewModelOf(::QueriesViewModel)
}