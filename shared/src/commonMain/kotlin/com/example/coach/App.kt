package com.example.coach

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.compose.setSingletonImageLoaderFactory
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.image.createCoachImageLoader
import com.example.coach.core.link.AppLinks
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.push.CoachPush
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.SignOutReason
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.di.appModule
import com.example.coach.feature.account.DeleteAccountContract
import com.example.coach.feature.account.DeleteAccountScreen
import com.example.coach.feature.account.DeleteAccountViewModel
import com.example.coach.feature.booking.BookSessionContract
import com.example.coach.feature.booking.BookSessionScreen
import com.example.coach.feature.booking.BookSessionViewModel
import com.example.coach.feature.booking.MoveSessionContract
import com.example.coach.feature.booking.MoveSessionScreen
import com.example.coach.feature.booking.MoveSessionViewModel
import com.example.coach.feature.booking.SessionDetailContract
import com.example.coach.feature.booking.SessionDetailScreen
import com.example.coach.feature.booking.SessionDetailViewModel
import com.example.coach.feature.booking.SessionHoursContract
import com.example.coach.feature.booking.SessionHoursScreen
import com.example.coach.feature.booking.SessionHoursViewModel
import com.example.coach.feature.booking.SessionSummaryContract
import com.example.coach.feature.booking.SessionSummaryScreen
import com.example.coach.feature.booking.SessionSummaryViewModel
import com.example.coach.feature.booking.SessionTimesContract
import com.example.coach.feature.booking.SessionTimesScreen
import com.example.coach.feature.booking.SessionTimesViewModel
import com.example.coach.feature.booking.SessionsContract
import com.example.coach.feature.booking.SessionsScreen
import com.example.coach.feature.booking.SessionsViewModel
import com.example.coach.feature.booking.SuggestTimeContract
import com.example.coach.feature.booking.SuggestTimeScreen
import com.example.coach.feature.booking.SuggestTimeViewModel
import com.example.coach.feature.coacheehome.CoachDetailContract
import com.example.coach.feature.coacheehome.CoachDetailScreen
import com.example.coach.feature.coacheehome.CoachDetailViewModel
import com.example.coach.feature.coacheehome.CoachListContract
import com.example.coach.feature.coacheehome.CoachListScreen
import com.example.coach.feature.coacheehome.CoachListViewModel
import com.example.coach.feature.coacheehome.CoacheeHomeContract
import com.example.coach.feature.coacheehome.CoacheeHomeScreen
import com.example.coach.feature.coacheehome.CoacheeHomeViewModel
import com.example.coach.feature.coacheehome.CoacheeProfileContract
import com.example.coach.feature.coacheehome.CoacheeProfileScreen
import com.example.coach.feature.coacheehome.CoacheeProfileViewModel
import com.example.coach.feature.coachhome.CoachHomeContract
import com.example.coach.feature.coachhome.CoachHomeScreen
import com.example.coach.feature.coachhome.CoachHomeViewModel
import com.example.coach.feature.coachhome.CoachProfileContract
import com.example.coach.feature.coachhome.CoachProfileScreen
import com.example.coach.feature.coachhome.CoachProfileViewModel
import com.example.coach.feature.coachhome.CoachReadyContract
import com.example.coach.feature.coachhome.CoachReadyScreen
import com.example.coach.feature.coachhome.CoachReadyViewModel
import com.example.coach.feature.coachhome.EditCoachProfileContract
import com.example.coach.feature.coachhome.EditCoachProfileScreen
import com.example.coach.feature.coachhome.EditCoachProfileViewModel
import com.example.coach.feature.gallery.ComponentGalleryScreen
import com.example.coach.feature.home.HomeTabs
import com.example.coach.feature.learner.LearnerContract
import com.example.coach.feature.learner.LearnerScreen
import com.example.coach.feature.learner.LearnerViewModel
import com.example.coach.feature.learner.LearnersContract
import com.example.coach.feature.learner.LearnersScreen
import com.example.coach.feature.learner.LearnersViewModel
import com.example.coach.feature.onboarding.LandingContract
import com.example.coach.feature.onboarding.LandingScreen
import com.example.coach.feature.onboarding.LandingViewModel
import com.example.coach.feature.onboarding.MobileVerificationContract
import com.example.coach.feature.onboarding.MobileVerificationScreen
import com.example.coach.feature.onboarding.MobileVerificationViewModel
import com.example.coach.feature.onboarding.SelfieCaptureContract
import com.example.coach.feature.onboarding.SelfieCaptureScreen
import com.example.coach.feature.onboarding.SelfieCaptureViewModel
import com.example.coach.feature.onboarding.SplashContract
import com.example.coach.feature.onboarding.SplashScreen
import com.example.coach.feature.onboarding.SplashViewModel
import com.example.coach.feature.onboarding.VerifyOtpContract
import com.example.coach.feature.onboarding.VerifyOtpScreen
import com.example.coach.feature.onboarding.VerifyOtpViewModel
import com.example.coach.feature.onboarding.WelcomeContract
import com.example.coach.feature.onboarding.WelcomeScreen
import com.example.coach.feature.onboarding.WelcomeViewModel
import com.example.coach.feature.onboarding.YourNameContract
import com.example.coach.feature.onboarding.YourNameScreen
import com.example.coach.feature.onboarding.YourNameViewModel
import com.example.coach.feature.practice.PracticeCardContract
import com.example.coach.feature.practice.PracticeCardViewModel
import com.example.coach.feature.practice.PracticeContract
import com.example.coach.feature.practice.PracticeScreen
import com.example.coach.feature.practice.PracticeViewModel
import com.example.coach.feature.queries.QueriesContract
import com.example.coach.feature.queries.QueriesScreen
import com.example.coach.feature.queries.QueriesViewModel
import com.example.coach.feature.reviews.MyReviewsContract
import com.example.coach.feature.reviews.MyReviewsScreen
import com.example.coach.feature.reviews.MyReviewsViewModel
import com.example.coach.feature.sendinterest.SendInterestContract
import com.example.coach.feature.sendinterest.SendInterestScreen
import com.example.coach.feature.sendinterest.SendInterestViewModel
import com.example.coach.navigation.AfterSessionHost
import com.example.coach.navigation.HomeTab
import com.example.coach.navigation.NavViewModel
import com.example.coach.navigation.Routes
import com.example.coach.navigation.isTab
import com.example.coach.navigation.isWorthShowing
import com.example.coach.navigation.openNotification
import com.example.coach.navigation.openSharedCoach
import com.example.coach.navigation.startStack
import io.ktor.client.HttpClient
import kmp.push.Push
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
    CoachTheme {
        // Shows through while screens fade into each other. The window behind it
        // follows the phone's setting on Android only.
        Box(modifier = Modifier.fillMaxSize().background(CoachTheme.colors.backgroundMain)) {
            CoachApp()
        }
    }
}

@Composable
private fun CoachApp() {
    // Starts Koin once per process. When Android recreates the activity, this
    // attaches to the running instance, so singletons and kept ViewModels still match.
    KoinApplication(
        configuration = koinConfiguration(declaration = { modules(appModule) }),
        content = {
            val navViewModel: NavViewModel = koinViewModel()
            val session: SessionManager = koinInject()
            val mediaClient: HttpClient = koinInject(named("media"))
            setSingletonImageLoaderFactory { context -> createCoachImageLoader(context, mediaClient) }

            val visibility: AppVisibility = koinInject()
            LifecycleStartEffect(visibility) {
                visibility.onShown()
                onStopOrDispose { visibility.onHidden() }
            }

            LaunchedEffect(session) {
                session.roleSwitches.collect { navViewModel.resetTo(SessionState.Active(it).startStack()) }
            }

            val push: CoachPush = koinInject()
            LaunchedEffect(push) {
                push.start()
                Push.showInForeground = { navViewModel.isWorthShowing(it, session.activeRole) }
                Push.opened.collectLatest { navViewModel.openNotification(it, session) }
            }

            LaunchedEffect(session) {
                AppLinks.openedCoaches.collectLatest { navViewModel.openSharedCoach(it, session) }
            }

            // The first screen on the stack, because guests see a home screen too.
            LaunchedEffect(push) {
                snapshotFlow { navViewModel.backStack.first() }
                    .first { it == Routes.CoacheeHome || it == Routes.CoachHome }
                push.askPermission()
            }

            // A session can end on any screen, by choice or because it expired.
            LaunchedEffect(session) {
                session.signOuts.collect { reason ->
                    navViewModel.signOut()
                    when (reason) {
                        SignOutReason.Requested -> Unit
                        SignOutReason.Expired -> CoachSnackbarManager.show(
                            "Your session has ended. Please sign in again",
                            CoachSnackbarType.Warning
                        )
                        SignOutReason.AccountDeleted ->
                            CoachSnackbarManager.show("Your account was deleted", CoachSnackbarType.Success)
                    }
                }
            }

            val queries: QueriesRepository = koinInject()
            val isCoach = navViewModel.backStack.first() == Routes.CoachHome
            val inbox by remember(isCoach) { queries.inbox(asCoach = isCoach) }.collectAsState()
            HomeTabs(
                selected = navViewModel.selectedTab,
                hasUnreadChats = inbox.hasUnread,
                onSelect = navViewModel::openTab
            ) {
                NavDisplay(
                    modifier = Modifier,
                    backStack = navViewModel.backStack,
                    onBack = { navViewModel.pop() },
                    // Gives each screen on the back stack its own ViewModels and clears
                    // them when it leaves. Without this they belong to the whole app, so
                    // a screen opened again shows the previous visit's (or person's) state.
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    ),
                    entryProvider = entryProvider {
                        entry<Routes.Splash> {
                            val splashViewModel: SplashViewModel = koinViewModel()
                            val state by splashViewModel.state.collectAsState()

                            LaunchedEffect(splashViewModel) {
                                splashViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is SplashContract.Effect.SessionResolved -> {
                                            navViewModel.openStart(effect.session.startStack())
                                        }
                                    }
                                }
                            }

                            SplashScreen(
                                state = state,
                                onIntent = { intent ->
                                    splashViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Landing> {
                            val landingViewModel: LandingViewModel = koinViewModel()
                            val state by landingViewModel.state.collectAsState()

                            LandingScreen(
                                state = state,
                                onIntent = { intent ->
                                    when (intent) {
                                        LandingContract.Intent.GetStartedClicked -> {
                                            navViewModel.navigateTo(Routes.Welcome)
                                        }
                                        else -> landingViewModel.handleIntent(intent)
                                    }
                                }
                            )
                        }
                        entry<Routes.Welcome> {
                            val welcomeViewModel: WelcomeViewModel = koinViewModel()
                            val state by welcomeViewModel.state.collectAsState()

                            LaunchedEffect(welcomeViewModel) {
                                welcomeViewModel.effect.collect { effect ->
                                    when (effect) {
                                        WelcomeContract.Effect.NavigateToCoachRegistration,
                                        WelcomeContract.Effect.NavigateToCoacheeRegistration -> {
                                            navViewModel.navigateTo(Routes.MobileVerification)
                                        }
                                        WelcomeContract.Effect.NavigateToGuestHome -> {
                                            // Plain push (not resetTo) so back returns to Welcome,
                                            // giving guests a natural path to sign up.
                                            navViewModel.navigateTo(Routes.CoacheeHome)
                                        }
                                        is WelcomeContract.Effect.SessionReady -> {
                                            navViewModel.openStart(effect.session.startStack())
                                        }
                                        is WelcomeContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            WelcomeScreen(
                                state = state,
                                onIntent = { intent ->
                                    welcomeViewModel.handleIntent(intent)
                                },
                                onBack = if (navViewModel.backStack.size > 1) navViewModel::pop else null
                            )
                        }
                        entry<Routes.MobileVerification> {
                            val mobileViewModel: MobileVerificationViewModel = koinViewModel()
                            val state by mobileViewModel.state.collectAsState()

                            LaunchedEffect(mobileViewModel) {
                                mobileViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is MobileVerificationContract.Effect.MapsToOtp -> {
                                            navViewModel.navigateTo(Routes.VerifyOtp(effect.number))
                                        }
                                        MobileVerificationContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is MobileVerificationContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            MobileVerificationScreen(
                                state = state,
                                onIntent = { intent ->
                                    mobileViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.VerifyOtp> { key ->
                            val verifyOtpViewModel: VerifyOtpViewModel = koinViewModel()
                            val state by verifyOtpViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                verifyOtpViewModel.handleIntent(VerifyOtpContract.Intent.Load(key.phoneNumber))
                            }

                            LaunchedEffect(verifyOtpViewModel) {
                                verifyOtpViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is VerifyOtpContract.Effect.SessionResolved -> {
                                            // New accounts go on to their name and photo, returning ones that
                                            // already have it go straight home.
                                            navViewModel.openStart(effect.session.startStack())
                                        }
                                        VerifyOtpContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is VerifyOtpContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            VerifyOtpScreen(
                                state = state,
                                onIntent = { intent ->
                                    verifyOtpViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.YourName> {
                            val yourNameViewModel: YourNameViewModel = koinViewModel()
                            val state by yourNameViewModel.state.collectAsState()

                            LaunchedEffect(yourNameViewModel) {
                                yourNameViewModel.effect.collect { effect ->
                                    when (effect) {
                                        YourNameContract.Effect.NavigateToPhoto -> {
                                            navViewModel.navigateTo(Routes.SelfieCapture, popUpTo = Routes.Welcome)
                                        }
                                        YourNameContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is YourNameContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            YourNameScreen(state = state, onIntent = yourNameViewModel::handleIntent)
                        }
                        entry<Routes.SelfieCapture> {
                            val selfieViewModel: SelfieCaptureViewModel = koinViewModel()
                            val state by selfieViewModel.state.collectAsState()

                            LaunchedEffect(selfieViewModel) {
                                selfieViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is SelfieCaptureContract.Effect.CompleteOnboarding -> {
                                            // Onboarding finished — the role-specific home becomes
                                            // the new root so back can't re-enter onboarding screens.
                                            val home = session.state.value.startStack()
                                            navViewModel.openStart(
                                                if (effect.isCoach) home + Routes.EditCoachProfile(ProfileSection.PRICING.name) else home
                                            )
                                        }
                                        SelfieCaptureContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is SelfieCaptureContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SelfieCaptureScreen(
                                state = state,
                                onIntent = { intent ->
                                    selfieViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.CoacheeHome> {
                            val coacheeHomeViewModel: CoacheeHomeViewModel = koinViewModel()
                            val state by coacheeHomeViewModel.state.collectAsState()

                            LaunchedEffect(coacheeHomeViewModel) {
                                coacheeHomeViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is CoacheeHomeContract.Effect.NavigateToCoachList -> {
                                            navViewModel.navigateTo(Routes.CoachList(effect.categoryId))
                                        }
                                        is CoacheeHomeContract.Effect.NavigateToCoachDetail -> {
                                            navViewModel.navigateTo(Routes.CoachDetail(effect.coachId))
                                        }
                                        CoacheeHomeContract.Effect.NavigateToGallery -> {
                                            navViewModel.navigateTo(Routes.ComponentGallery)
                                        }
                                        is CoacheeHomeContract.Effect.NavigateToSession -> {
                                            navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
                                        }
                                        is CoacheeHomeContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                        is CoacheeHomeContract.Effect.NavigateToBookSession -> {
                                            navViewModel.navigateTo(Routes.BookSession(effect.coachId, effect.startsAtEpochMs))
                                        }
                                        CoacheeHomeContract.Effect.NavigateToWelcome -> {
                                            navViewModel.signUp()
                                        }
                                        CoacheeHomeContract.Effect.NavigateToCoacheeProfile -> {
                                            navViewModel.openTab(HomeTab.Profile)
                                        }
                                    }
                                }
                            }

                            val practiceViewModel: PracticeCardViewModel = koinViewModel()
                            val practice by practiceViewModel.state.collectAsState()
                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(practiceViewModel, isAppVisible) {
                                if (isAppVisible) practiceViewModel.handleIntent(PracticeCardContract.Intent.OnShown)
                            }

                            LaunchedEffect(practiceViewModel) {
                                practiceViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is PracticeCardContract.Effect.NavigateToPractice -> {
                                            navViewModel.navigateTo(Routes.Practice(effect.threadId))
                                        }
                                    }
                                }
                            }

                            AfterSessionHost(navViewModel, isAppVisible) { afterSession ->
                                CoacheeHomeScreen(
                                    state = state,
                                    onIntent = { intent ->
                                        coacheeHomeViewModel.handleIntent(intent)
                                    },
                                    afterSession = afterSession,
                                    practice = practice,
                                    onPracticeIntent = { intent ->
                                        practiceViewModel.handleIntent(intent)
                                    }
                                )
                            }
                        }
                        entry<Routes.CoachList> { key ->
                            val coachListViewModel: CoachListViewModel = koinViewModel()
                            val state by coachListViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                coachListViewModel.handleIntent(CoachListContract.Intent.Load(key.categoryId))
                            }

                            LaunchedEffect(coachListViewModel) {
                                coachListViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is CoachListContract.Effect.NavigateToCoachDetail -> {
                                            navViewModel.navigateTo(Routes.CoachDetail(effect.coachId))
                                        }
                                        CoachListContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        CoachListContract.Effect.NavigateToWelcome -> {
                                            navViewModel.signUp()
                                        }
                                        is CoachListContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message)
                                        }
                                    }
                                }
                            }

                            CoachListScreen(
                                state = state,
                                onIntent = { intent ->
                                    coachListViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.CoachDetail> { key ->
                            val coachDetailViewModel: CoachDetailViewModel = koinViewModel()
                            val state by coachDetailViewModel.state.collectAsState()

                            LaunchedEffect(key, navViewModel.refreshes) {
                                coachDetailViewModel.handleIntent(CoachDetailContract.Intent.Load(key.coachId))
                            }

                            LaunchedEffect(coachDetailViewModel) {
                                coachDetailViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is CoachDetailContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                        CoachDetailContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is CoachDetailContract.Effect.NavigateToBookSession -> {
                                            navViewModel.navigateTo(Routes.BookSession(effect.coachId, effect.startsAtEpochMs))
                                        }
                                        is CoachDetailContract.Effect.NavigateToChat -> {
                                            navViewModel.navigateTo(Routes.Queries(effect.threadId, draft = effect.draft))
                                        }
                                        CoachDetailContract.Effect.NavigateToWelcome -> {
                                            navViewModel.signUp(key.coachId)
                                        }
                                        is CoachDetailContract.Effect.NavigateToSendInterest -> {
                                            navViewModel.navigateTo(Routes.SendInterest(effect.coachId, effect.draft))
                                        }
                                    }
                                }
                            }

                            CoachDetailScreen(
                                state = state,
                                onIntent = { intent ->
                                    coachDetailViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.CoachHome> {
                            val coachHomeViewModel: CoachHomeViewModel = koinViewModel()
                            val state by coachHomeViewModel.state.collectAsState()

                            LaunchedEffect(coachHomeViewModel) {
                                coachHomeViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is CoachHomeContract.Effect.NavigateToEditProfile -> {
                                            navViewModel.navigateTo(
                                                Routes.EditCoachProfile(effect.section?.name)
                                            )
                                        }
                                        CoachHomeContract.Effect.NavigateToCoachProfile -> {
                                            navViewModel.openTab(HomeTab.Profile)
                                        }
                                        CoachHomeContract.Effect.NavigateToChats -> {
                                            navViewModel.openTab(HomeTab.Chats)
                                        }
                                        is CoachHomeContract.Effect.NavigateToChat -> {
                                            navViewModel.navigateTo(Routes.Queries(effect.threadId))
                                        }
                                        is CoachHomeContract.Effect.NavigateToSessionHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours(atPlace = effect.atPlace))
                                        }
                                        CoachHomeContract.Effect.NavigateToSessionTimes -> {
                                            navViewModel.navigateTo(Routes.SessionTimes)
                                        }
                                        is CoachHomeContract.Effect.NavigateToSession -> {
                                            navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
                                        }
                                        CoachHomeContract.Effect.NavigateToLearners -> {
                                            navViewModel.navigateTo(Routes.Learners)
                                        }
                                        CoachHomeContract.Effect.NavigateToReviews -> {
                                            navViewModel.navigateTo(Routes.MyReviews)
                                        }
                                        CoachHomeContract.Effect.NavigateToGallery -> {
                                            navViewModel.navigateTo(Routes.ComponentGallery)
                                        }
                                        is CoachHomeContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            val isAppVisible by visibility.isVisible.collectAsState()

                            AfterSessionHost(navViewModel, isAppVisible) { afterSession ->
                                CoachHomeScreen(
                                    state = state,
                                    onIntent = { intent ->
                                        coachHomeViewModel.handleIntent(intent)
                                    },
                                    afterSession = afterSession
                                )
                            }
                        }
                        entry<Routes.CoachProfile> {
                            val coachProfileViewModel: CoachProfileViewModel = koinViewModel()
                            val state by coachProfileViewModel.state.collectAsState()

                            LaunchedEffect(Unit) {
                                coachProfileViewModel.handleIntent(CoachProfileContract.Intent.Load)
                            }

                            LaunchedEffect(coachProfileViewModel) {
                                coachProfileViewModel.effect.collect { effect ->
                                    when (effect) {
                                        CoachProfileContract.Effect.NavigateToEdit -> {
                                            navViewModel.navigateTo(Routes.EditCoachProfile(null))
                                        }
                                        CoachProfileContract.Effect.NavigateToDeleteAccount -> {
                                            navViewModel.navigateTo(Routes.DeleteAccount)
                                        }
                                        is CoachProfileContract.Effect.NavigateToPage -> {
                                            navViewModel.navigateTo(Routes.CoachDetail(effect.coachId))
                                        }
                                        CoachProfileContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is CoachProfileContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            CoachProfileScreen(
                                state = state,
                                onIntent = { intent ->
                                    coachProfileViewModel.handleIntent(intent)
                                },
                                isTab = remember { navViewModel.backStack.isTab(Routes.CoachProfile) }
                            )
                        }
                        entry<Routes.CoacheeProfile> {
                            val coacheeProfileViewModel: CoacheeProfileViewModel = koinViewModel()
                            val state by coacheeProfileViewModel.state.collectAsState()

                            DisposableEffect(state.hasUnsavedChanges) {
                                navViewModel.hasUnsavedChanges = state.hasUnsavedChanges
                                onDispose { navViewModel.hasUnsavedChanges = false }
                            }

                            LaunchedEffect(Unit) {
                                coacheeProfileViewModel.handleIntent(CoacheeProfileContract.Intent.Load)
                            }

                            LaunchedEffect(coacheeProfileViewModel) {
                                coacheeProfileViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is CoacheeProfileContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                        CoacheeProfileContract.Effect.NavigateToDeleteAccount -> {
                                            navViewModel.navigateTo(Routes.DeleteAccount)
                                        }
                                        CoacheeProfileContract.Effect.NavigateToWelcome -> {
                                            navViewModel.navigateTo(Routes.Welcome)
                                        }
                                        CoacheeProfileContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                    }
                                }
                            }

                            CoacheeProfileScreen(
                                state = state,
                                onIntent = { intent ->
                                    coacheeProfileViewModel.handleIntent(intent)
                                },
                                isTab = remember { navViewModel.backStack.isTab(Routes.CoacheeProfile) }
                            )
                        }
                        entry<Routes.DeleteAccount> {
                            val deleteAccountViewModel: DeleteAccountViewModel = koinViewModel()
                            val state by deleteAccountViewModel.state.collectAsState()

                            LaunchedEffect(deleteAccountViewModel) {
                                deleteAccountViewModel.effect.collect { effect ->
                                    when (effect) {
                                        DeleteAccountContract.Effect.NavigateBack -> navViewModel.pop()
                                        is DeleteAccountContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            DeleteAccountScreen(state = state, onIntent = deleteAccountViewModel::handleIntent)
                        }
                        entry<Routes.EditCoachProfile> { key ->
                            val editProfileViewModel: EditCoachProfileViewModel = koinViewModel()
                            val state by editProfileViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                editProfileViewModel.handleIntent(
                                    EditCoachProfileContract.Intent.Load(
                                        key.section?.let { ProfileSection.valueOf(it) }
                                    )
                                )
                            }

                            LaunchedEffect(editProfileViewModel) {
                                editProfileViewModel.effect.collect { effect ->
                                    when (effect) {
                                        EditCoachProfileContract.Effect.NavigateToSessionHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours())
                                        }
                                        EditCoachProfileContract.Effect.NavigateToReady -> {
                                            navViewModel.pop()
                                            navViewModel.navigateTo(Routes.CoachReady)
                                        }
                                        EditCoachProfileContract.Effect.ContinueWithSessionHours -> {
                                            navViewModel.pop()
                                            navViewModel.navigateTo(Routes.SessionHours())
                                        }
                                        EditCoachProfileContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is EditCoachProfileContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            EditCoachProfileScreen(
                                state = state,
                                onIntent = { intent ->
                                    editProfileViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.SendInterest> { key ->
                            val sendInterestViewModel: SendInterestViewModel = koinViewModel()
                            val state by sendInterestViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                sendInterestViewModel.handleIntent(SendInterestContract.Intent.Load(key.coachId, key.draft))
                            }

                            LaunchedEffect(sendInterestViewModel) {
                                sendInterestViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is SendInterestContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                        SendInterestContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        SendInterestContract.Effect.NavigateToQueries -> {
                                            // Closes the submitted form: it must not be reachable
                                            // via back (re-submit -> duplicate query).
                                            navViewModel.openTab(HomeTab.Chats)
                                        }
                                    }
                                }
                            }

                            SendInterestScreen(
                                state = state,
                                onIntent = { intent ->
                                    sendInterestViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Queries> { key ->
                            val queriesViewModel: QueriesViewModel = koinViewModel()
                            val state by queriesViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                queriesViewModel.handleIntent(QueriesContract.Intent.Load(key.threadId, key.rate, key.draft, key.rating))
                            }

                            DisposableEffect(state.selectedThread?.id) {
                                navViewModel.openThreadId = state.selectedThread?.id
                                onDispose { navViewModel.openThreadId = null }
                            }

                            DisposableEffect(queriesViewModel) {
                                onDispose { queriesViewModel.handleIntent(QueriesContract.Intent.OnHidden) }
                            }

                            LaunchedEffect(queriesViewModel) {
                                navViewModel.chatRequests.collect {
                                    queriesViewModel.handleIntent(QueriesContract.Intent.OnChatRequested(it))
                                }
                            }

                            LaunchedEffect(queriesViewModel) {
                                queriesViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is QueriesContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                        QueriesContract.Effect.NavigateToHome -> {
                                            navViewModel.openTab(HomeTab.Home)
                                        }
                                        is QueriesContract.Effect.NavigateToBookSession -> {
                                            navViewModel.navigateTo(Routes.BookSession(effect.coachId, effect.startsAtEpochMs))
                                        }
                                        is QueriesContract.Effect.NavigateToSuggestTime -> {
                                            navViewModel.navigateTo(Routes.SuggestTime(effect.threadId, effect.coachId, effect.name))
                                        }
                                        is QueriesContract.Effect.NavigateToCoach -> {
                                            navViewModel.returnToOrOpen(Routes.CoachDetail(effect.coachId), keepCurrent = state.hasDraft)
                                        }
                                        is QueriesContract.Effect.NavigateToLearner -> {
                                            val notes = Routes.Learner(effect.threadId, effect.name, effect.accountDeleted)
                                            navViewModel.returnToOrOpen(notes, keepCurrent = state.hasDraft)
                                        }
                                        QueriesContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                    }
                                }
                            }

                            QueriesScreen(
                                state = state,
                                onIntent = { intent ->
                                    queriesViewModel.handleIntent(intent)
                                },
                                isTab = remember { navViewModel.backStack.isTab(key) }
                            )
                        }
                        entry<Routes.BookSession> { key ->
                            val bookSessionViewModel: BookSessionViewModel = koinViewModel()
                            val state by bookSessionViewModel.state.collectAsState()

                            // Again whenever it is shown: a time may have become free meanwhile.
                            LifecycleStartEffect(key) {
                                bookSessionViewModel.handleIntent(BookSessionContract.Intent.Load(key.coachId, key.startsAtEpochMs))
                                onStopOrDispose {}
                            }

                            DisposableEffect(state.booked != null) {
                                navViewModel.isFormSent = state.booked != null
                                onDispose { navViewModel.isFormSent = false }
                            }

                            LaunchedEffect(bookSessionViewModel) {
                                bookSessionViewModel.effect.collect { effect ->
                                    when (effect) {
                                        BookSessionContract.Effect.NavigateToSessions -> {
                                            // Back must not return to the form of a session that is booked.
                                            navViewModel.openTab(HomeTab.Sessions)
                                        }
                                        BookSessionContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is BookSessionContract.Effect.NavigateToMessage -> {
                                            navViewModel.navigateTo(
                                                effect.threadId?.let { Routes.Queries(it, draft = effect.draft) }
                                                    ?: Routes.SendInterest(effect.coachId, effect.draft)
                                            )
                                        }
                                        is BookSessionContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            BookSessionScreen(
                                state = state,
                                onIntent = { intent ->
                                    bookSessionViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.MoveSession> { key ->
                            val moveSessionViewModel: MoveSessionViewModel = koinViewModel()
                            val state by moveSessionViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                moveSessionViewModel.handleIntent(MoveSessionContract.Intent.Load(key.bookingId))
                            }

                            LaunchedEffect(moveSessionViewModel) {
                                moveSessionViewModel.effect.collect { effect ->
                                    when (effect) {
                                        MoveSessionContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is MoveSessionContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            MoveSessionScreen(
                                state = state,
                                onIntent = { intent ->
                                    moveSessionViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.SessionSummary> { key ->
                            val sessionSummaryViewModel: SessionSummaryViewModel = koinViewModel()
                            val state by sessionSummaryViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                sessionSummaryViewModel.handleIntent(SessionSummaryContract.Intent.Load(key.bookingId))
                            }

                            LaunchedEffect(sessionSummaryViewModel) {
                                sessionSummaryViewModel.effect.collect { effect ->
                                    when (effect) {
                                        SessionSummaryContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is SessionSummaryContract.Effect.NavigateToPractice -> {
                                            // The summary is saved, so back leads past it.
                                            navViewModel.pop()
                                            navViewModel.navigateTo(Routes.Practice(effect.threadId))
                                        }
                                        is SessionSummaryContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SessionSummaryScreen(
                                state = state,
                                onIntent = { intent ->
                                    sessionSummaryViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.SuggestTime> { key ->
                            val suggestTimeViewModel: SuggestTimeViewModel = koinViewModel()
                            val state by suggestTimeViewModel.state.collectAsState()

                            LaunchedEffect(key) {
                                suggestTimeViewModel.handleIntent(SuggestTimeContract.Intent.Load(key.threadId, key.coachId))
                            }

                            LaunchedEffect(suggestTimeViewModel) {
                                suggestTimeViewModel.effect.collect { effect ->
                                    when (effect) {
                                        SuggestTimeContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        SuggestTimeContract.Effect.Sent -> {
                                            navViewModel.pop()
                                            // The chat shows it. It isn't below when this was opened from a session.
                                            if (navViewModel.backStack.last() !is Routes.Queries) {
                                                navViewModel.navigateTo(Routes.Queries(key.threadId))
                                            }
                                        }
                                        SuggestTimeContract.Effect.NavigateToHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours())
                                        }
                                        is SuggestTimeContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SuggestTimeScreen(
                                name = key.name,
                                state = state,
                                onIntent = { intent ->
                                    suggestTimeViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Sessions> {
                            val sessionsViewModel: SessionsViewModel = koinViewModel()
                            val state by sessionsViewModel.state.collectAsState()

                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(sessionsViewModel, isAppVisible) {
                                if (isAppVisible) sessionsViewModel.handleIntent(SessionsContract.Intent.OnShown)
                            }

                            LaunchedEffect(sessionsViewModel) {
                                sessionsViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is SessionsContract.Effect.NavigateToSession -> {
                                            navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
                                        }
                                        SessionsContract.Effect.NavigateToHome -> {
                                            navViewModel.openTab(HomeTab.Home)
                                        }
                                        SessionsContract.Effect.NavigateToSessionHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours())
                                        }
                                        SessionsContract.Effect.NavigateToLearners -> {
                                            navViewModel.navigateTo(Routes.Learners)
                                        }
                                        SessionsContract.Effect.NavigateToSessionTimes -> {
                                            navViewModel.navigateTo(Routes.SessionTimes)
                                        }
                                        SessionsContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is SessionsContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SessionsScreen(
                                state = state,
                                onIntent = { intent ->
                                    sessionsViewModel.handleIntent(intent)
                                },
                                isTab = remember { navViewModel.backStack.isTab(Routes.Sessions) }
                            )
                        }
                        entry<Routes.SessionDetail> { key ->
                            val sessionDetailViewModel: SessionDetailViewModel = koinViewModel()
                            val state by sessionDetailViewModel.state.collectAsState()
                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(key, isAppVisible, navViewModel.refreshes) {
                                if (isAppVisible) {
                                    sessionDetailViewModel.handleIntent(SessionDetailContract.Intent.Load(key.bookingId))
                                }
                            }

                            LaunchedEffect(sessionDetailViewModel) {
                                sessionDetailViewModel.effect.collect { effect ->
                                    when (effect) {
                                        is SessionDetailContract.Effect.NavigateToChat -> {
                                            navViewModel.navigateTo(Routes.Queries(effect.threadId, effect.rate, effect.draft))
                                        }
                                        is SessionDetailContract.Effect.NavigateToBookSession -> {
                                            navViewModel.navigateTo(Routes.BookSession(effect.coachId, effect.startsAtEpochMs))
                                        }
                                        SessionDetailContract.Effect.NavigateToSessionHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours(atPlace = true))
                                        }
                                        is SessionDetailContract.Effect.NavigateToSuggestTime -> {
                                            navViewModel.navigateTo(Routes.SuggestTime(effect.threadId, effect.coachId, effect.name))
                                        }
                                        is SessionDetailContract.Effect.NavigateToMoveSession -> {
                                            navViewModel.navigateTo(Routes.MoveSession(effect.bookingId))
                                        }
                                        is SessionDetailContract.Effect.NavigateToSummary -> {
                                            navViewModel.navigateTo(Routes.SessionSummary(effect.bookingId))
                                        }
                                        is SessionDetailContract.Effect.NavigateToLearner -> {
                                            navViewModel.navigateTo(Routes.Learner(effect.threadId, effect.name))
                                        }
                                        is SessionDetailContract.Effect.NavigateToPractice -> {
                                            navViewModel.navigateTo(Routes.Practice(effect.threadId))
                                        }
                                        SessionDetailContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is SessionDetailContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SessionDetailScreen(
                                state = state,
                                onIntent = { intent ->
                                    sessionDetailViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Learners> {
                            val learnersViewModel: LearnersViewModel = koinViewModel()
                            val state by learnersViewModel.state.collectAsState()

                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(learnersViewModel, isAppVisible) {
                                if (isAppVisible) learnersViewModel.handleIntent(LearnersContract.Intent.OnShown)
                            }

                            LaunchedEffect(learnersViewModel) {
                                learnersViewModel.effect.collect { effect ->
                                    when (effect) {
                                        LearnersContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is LearnersContract.Effect.NavigateToLearner -> {
                                            navViewModel.navigateTo(Routes.Learner(effect.threadId, effect.name, effect.accountDeleted))
                                        }
                                        is LearnersContract.Effect.NavigateToChat -> {
                                            navViewModel.navigateTo(Routes.Queries(effect.threadId, draft = effect.draft))
                                        }
                                        is LearnersContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            LearnersScreen(
                                state = state,
                                onIntent = { intent ->
                                    learnersViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Learner> { key ->
                            val learnerViewModel: LearnerViewModel = koinViewModel()
                            val state by learnerViewModel.state.collectAsState()
                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(key, isAppVisible) {
                                if (isAppVisible) learnerViewModel.handleIntent(LearnerContract.Intent.Load(key.threadId))
                            }

                            LaunchedEffect(learnerViewModel) {
                                learnerViewModel.effect.collect { effect ->
                                    when (effect) {
                                        LearnerContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is LearnerContract.Effect.NavigateToPractice -> {
                                            navViewModel.navigateTo(Routes.Practice(effect.threadId))
                                        }
                                        is LearnerContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            LearnerScreen(
                                name = key.name,
                                state = state,
                                isAccountDeleted = key.accountDeleted,
                                onIntent = { intent ->
                                    learnerViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.Practice> { key ->
                            val practiceViewModel: PracticeViewModel = koinViewModel()
                            val state by practiceViewModel.state.collectAsState()
                            val isAppVisible by visibility.isVisible.collectAsState()

                            LaunchedEffect(key, isAppVisible, navViewModel.refreshes) {
                                if (isAppVisible) practiceViewModel.handleIntent(PracticeContract.Intent.Load(key.threadId))
                            }

                            DisposableEffect(state.hasUnsavedChanges) {
                                navViewModel.hasUnsavedChanges = state.hasUnsavedChanges
                                onDispose { navViewModel.hasUnsavedChanges = false }
                            }

                            LaunchedEffect(practiceViewModel) {
                                practiceViewModel.effect.collect { effect ->
                                    when (effect) {
                                        PracticeContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is PracticeContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            PracticeScreen(
                                state = state,
                                onIntent = { intent ->
                                    practiceViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.SessionHours> { route ->
                            val sessionHoursViewModel: SessionHoursViewModel = koinViewModel()
                            val state by sessionHoursViewModel.state.collectAsState()

                            LaunchedEffect(sessionHoursViewModel) {
                                sessionHoursViewModel.effect.collect { effect ->
                                    when (effect) {
                                        SessionHoursContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        SessionHoursContract.Effect.NavigateToReady -> {
                                            // Below may be a form with unsaved changes, or a chat.
                                            navViewModel.pop()
                                            navViewModel.navigateTo(Routes.CoachReady)
                                        }
                                        SessionHoursContract.Effect.NavigateToSessionTimes -> {
                                            navViewModel.navigateTo(Routes.SessionTimes)
                                        }
                                        is SessionHoursContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            SessionHoursScreen(
                                state = state,
                                onIntent = { intent ->
                                    sessionHoursViewModel.handleIntent(intent)
                                },
                                atPlace = route.atPlace
                            )
                        }
                        entry<Routes.CoachReady> {
                            val coachReadyViewModel: CoachReadyViewModel = koinViewModel()
                            val state by coachReadyViewModel.state.collectAsState()

                            val shareText = rememberShareText()

                            LaunchedEffect(coachReadyViewModel) {
                                coachReadyViewModel.effect.collect { effect ->
                                    when (effect) {
                                        CoachReadyContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        is CoachReadyContract.Effect.ShareText -> shareText(effect.text)
                                        is CoachReadyContract.Effect.ShowSnackbar -> {
                                            CoachSnackbarManager.show(effect.message, effect.type)
                                        }
                                    }
                                }
                            }

                            CoachReadyScreen(state = state, onIntent = coachReadyViewModel::handleIntent)
                        }
                        entry<Routes.SessionTimes> {
                            val sessionTimesViewModel: SessionTimesViewModel = koinViewModel()
                            val state by sessionTimesViewModel.state.collectAsState()

                            val shareText = rememberShareText()

                            LaunchedEffect(sessionTimesViewModel) {
                                sessionTimesViewModel.handleIntent(SessionTimesContract.Intent.Load)
                            }

                            LaunchedEffect(sessionTimesViewModel) {
                                sessionTimesViewModel.effect.collect { effect ->
                                    when (effect) {
                                        SessionTimesContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                        SessionTimesContract.Effect.NavigateToHours -> {
                                            navViewModel.navigateTo(Routes.SessionHours())
                                        }
                                        is SessionTimesContract.Effect.ShareText -> shareText(effect.text)
                                    }
                                }
                            }

                            SessionTimesScreen(
                                state = state,
                                onIntent = { intent ->
                                    sessionTimesViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.MyReviews> {
                            val myReviewsViewModel: MyReviewsViewModel = koinViewModel()
                            val state by myReviewsViewModel.state.collectAsState()

                            val isAppVisible by visibility.isVisible.collectAsState()
                            LaunchedEffect(myReviewsViewModel, isAppVisible, navViewModel.refreshes) {
                                while (isAppVisible) {
                                    myReviewsViewModel.handleIntent(MyReviewsContract.Intent.Load)
                                    delay(30.seconds)
                                }
                            }

                            DisposableEffect(state.hasUnsavedReply) {
                                navViewModel.hasUnsavedChanges = state.hasUnsavedReply
                                onDispose { navViewModel.hasUnsavedChanges = false }
                            }

                            LaunchedEffect(myReviewsViewModel) {
                                myReviewsViewModel.effect.collect { effect ->
                                    when (effect) {
                                        MyReviewsContract.Effect.NavigateBack -> {
                                            navViewModel.pop()
                                        }
                                    }
                                }
                            }

                            MyReviewsScreen(
                                state = state,
                                onIntent = { intent ->
                                    myReviewsViewModel.handleIntent(intent)
                                }
                            )
                        }
                        entry<Routes.ComponentGallery> {
                            ComponentGalleryScreen()
                        }
                    },
                    transitionSpec = { fadeIn() togetherWith fadeOut() }
                )
            }
        }
    )
}
