package com.example.coach.di

import com.example.coach.core.auth.AuthClient
import com.example.coach.core.auth.AuthTokenProvider
import com.example.coach.core.auth.MockAuthClient
import com.example.coach.core.auth.NoOpAuthTokenProvider
import com.example.coach.core.auth.createAuthClient
import com.example.coach.core.auth.createAuthTokenProvider
import com.example.coach.core.data.AccountCache
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.ChatDrafts
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.InterestRepository
import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.data.MockBookingRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.MockInterestRepository
import com.example.coach.core.data.MockLearnerRepository
import com.example.coach.core.data.MockPracticeRepository
import com.example.coach.core.data.MockProfileImageRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.data.MockSavedCoachRepository
import com.example.coach.core.data.MockUserRepository
import com.example.coach.core.data.PracticeRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.RemoteBookingRepository
import com.example.coach.core.data.RemoteCoachProfileRepository
import com.example.coach.core.data.RemoteCoachRepository
import com.example.coach.core.data.RemoteCoacheeProfileRepository
import com.example.coach.core.data.RemoteInterestRepository
import com.example.coach.core.data.RemoteLearnerRepository
import com.example.coach.core.data.RemotePracticeRepository
import com.example.coach.core.data.RemoteProfileImageRepository
import com.example.coach.core.data.RemoteQueriesRepository
import com.example.coach.core.data.RemoteReviewRepository
import com.example.coach.core.data.RemoteSavedCoachRepository
import com.example.coach.core.data.RemoteUserRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.data.SavedSessions
import com.example.coach.core.data.UserRepository
import com.example.coach.core.network.NetworkConfig
import com.example.coach.core.network.createMediaHttpClient
import com.example.coach.core.network.createPlatformHttpClient
import com.example.coach.core.network.createRepositoryScope
import com.example.coach.core.push.CoachPush
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionStore
import com.example.coach.core.session.SettingsSessionStore
import com.example.coach.feature.account.DeleteAccountViewModel
import com.example.coach.feature.aftersession.AfterSessionViewModel
import com.example.coach.feature.booking.BookSessionViewModel
import com.example.coach.feature.booking.MoveSessionViewModel
import com.example.coach.feature.booking.SessionDetailViewModel
import com.example.coach.feature.booking.SessionHoursViewModel
import com.example.coach.feature.booking.SessionSummaryViewModel
import com.example.coach.feature.booking.SessionTimesViewModel
import com.example.coach.feature.booking.SessionsViewModel
import com.example.coach.feature.booking.SuggestTimeViewModel
import com.example.coach.feature.coacheehome.CoachDetailViewModel
import com.example.coach.feature.coacheehome.CoachListViewModel
import com.example.coach.feature.coacheehome.CoacheeHomeViewModel
import com.example.coach.feature.coacheehome.CoacheeProfileViewModel
import com.example.coach.feature.coachhome.CoachHomeViewModel
import com.example.coach.feature.coachhome.CoachProfileViewModel
import com.example.coach.feature.coachhome.CoachReadyViewModel
import com.example.coach.feature.coachhome.EditCoachProfileViewModel
import com.example.coach.feature.learner.LearnerViewModel
import com.example.coach.feature.learner.LearnersViewModel
import com.example.coach.feature.onboarding.LandingViewModel
import com.example.coach.feature.onboarding.MobileVerificationViewModel
import com.example.coach.feature.onboarding.SelfieCaptureViewModel
import com.example.coach.feature.onboarding.SplashViewModel
import com.example.coach.feature.onboarding.VerifyOtpViewModel
import com.example.coach.feature.onboarding.WelcomeViewModel
import com.example.coach.feature.onboarding.YourNameViewModel
import com.example.coach.feature.practice.PracticeCardViewModel
import com.example.coach.feature.practice.PracticeViewModel
import com.example.coach.feature.queries.QueriesViewModel
import com.example.coach.feature.reviews.MyReviewsViewModel
import com.example.coach.feature.sendinterest.SendInterestViewModel
import com.example.coach.navigation.NavViewModel
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * One per process, whatever Koin does when Android recreates the activity.
 * Kept ViewModels go on polling through the instance they started with, so
 * `App.kt` has to report to that same one.
 */
private val appVisibility = AppVisibility()

/**
 * [NetworkConfig.useRemoteBackend] is the single switch between this backend
 * and the original in-memory Mock*Repository set — see handoff doc §12
 * ("repository-by-repository, no big-bang cutover") and
 * docs/backend-integration-handoff.md. Flip it off for UI-only iteration
 * without coach-backend running locally.
 */
val appModule = module {

    single<SessionStore> {
        if (NetworkConfig.useRemoteBackend) SettingsSessionStore(Settings()) else InMemorySessionStore()
    }
    single { SessionManager(get(), get(), get(), get()) }
    single { appVisibility }

    // Networking — only touched when useRemoteBackend is on, but always
    // registered so DI graph resolution doesn't depend on the flag's value.
    single { createRepositoryScope() }
    single<AuthTokenProvider> {
        if (NetworkConfig.useRemoteBackend) createAuthTokenProvider() else NoOpAuthTokenProvider()
    }
    single<AuthClient> {
        if (NetworkConfig.useRemoteBackend) createAuthClient(get()) else MockAuthClient()
    }
    single { createPlatformHttpClient(get()) }
    single(named("media")) { createMediaHttpClient() }

    single<CoachRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteCoachRepository(get(), get()) else MockCoachRepository(get())
    }
    single<CoachProfileRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteCoachProfileRepository(get(), get(), get(), get()) else MockCoachProfileRepository()
    }
    single<CoacheeProfileRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteCoacheeProfileRepository(get(), get(), get()) else MockCoacheeProfileRepository()
    }
    single<SavedCoachRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteSavedCoachRepository(get(), get(), get()) else MockSavedCoachRepository()
    }
    single<ProfileImageRepository> {
        if (NetworkConfig.useRemoteBackend) {
            RemoteProfileImageRepository(get(), get(named("media")))
        } else {
            MockProfileImageRepository()
        }
    }
    single { AccountCache(get(), get()) }
    single { ChatDrafts(get()) }
    single<QueriesRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteQueriesRepository(get(), get(), get(), get(), get()) else MockQueriesRepository()
    }
    single<InterestRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteInterestRepository(get()) else MockInterestRepository(get())
    }
    single { SavedSessions(get()) }
    single<BookingRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteBookingRepository(get(), get(), get()) else MockBookingRepository(get(), get())
    }
    single<LearnerRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteLearnerRepository(get()) else MockLearnerRepository()
    }
    single<PracticeRepository> {
        if (NetworkConfig.useRemoteBackend) RemotePracticeRepository(get(), get(), get()) else MockPracticeRepository()
    }
    single<ReviewRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteReviewRepository(get()) else MockReviewRepository()
    }
    single<UserRepository> {
        if (NetworkConfig.useRemoteBackend) RemoteUserRepository(get()) else MockUserRepository()
    }

    single { CoachPush(get(), get(), get(), get(), get(), get()) }

    viewModelOf(::NavViewModel)
    viewModelOf(::SplashViewModel)
    viewModelOf(::LandingViewModel)
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::MobileVerificationViewModel)
    viewModelOf(::VerifyOtpViewModel)
    viewModelOf(::YourNameViewModel)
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
    viewModelOf(::BookSessionViewModel)
    viewModelOf(::MoveSessionViewModel)
    viewModelOf(::SessionSummaryViewModel)
    viewModelOf(::SuggestTimeViewModel)
    viewModelOf(::SessionsViewModel)
    viewModelOf(::DeleteAccountViewModel)
    viewModelOf(::SessionDetailViewModel)
    viewModelOf(::SessionHoursViewModel)
    viewModelOf(::CoachReadyViewModel)
    viewModelOf(::SessionTimesViewModel)
    viewModelOf(::LearnerViewModel)
    viewModelOf(::LearnersViewModel)
    viewModelOf(::PracticeViewModel)
    viewModelOf(::PracticeCardViewModel)
    viewModelOf(::AfterSessionViewModel)
    viewModelOf(::MyReviewsViewModel)
}
