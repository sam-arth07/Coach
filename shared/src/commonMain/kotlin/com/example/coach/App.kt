package com.example.coach

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.compose.setSingletonImageLoaderFactory
import com.example.coach.core.image.createCoachImageLoader
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.push.CoachPush
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.SignOutReason
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import com.example.coach.di.appModule
import com.example.coach.feature.account.DeleteAccountContract
import com.example.coach.feature.account.DeleteAccountScreen
import com.example.coach.feature.account.DeleteAccountViewModel
import com.example.coach.feature.booking.BookSessionContract
import com.example.coach.feature.booking.BookSessionScreen
import com.example.coach.feature.booking.BookSessionViewModel
import com.example.coach.feature.booking.SessionDetailContract
import com.example.coach.feature.booking.SessionDetailScreen
import com.example.coach.feature.booking.SessionDetailViewModel
import com.example.coach.feature.booking.SessionHoursContract
import com.example.coach.feature.booking.SessionHoursScreen
import com.example.coach.feature.booking.SessionHoursViewModel
import com.example.coach.feature.booking.SessionsContract
import com.example.coach.feature.booking.SessionsScreen
import com.example.coach.feature.booking.SessionsViewModel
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
import com.example.coach.feature.coachhome.EditCoachProfileContract
import com.example.coach.feature.coachhome.EditCoachProfileScreen
import com.example.coach.feature.coachhome.EditCoachProfileViewModel
import com.example.coach.feature.gallery.ComponentGalleryScreen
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
import com.example.coach.feature.onboarding.VerificationSuccessContract
import com.example.coach.feature.onboarding.VerificationSuccessScreen
import com.example.coach.feature.onboarding.VerificationSuccessViewModel
import com.example.coach.feature.onboarding.VerifyOtpContract
import com.example.coach.feature.onboarding.VerifyOtpScreen
import com.example.coach.feature.onboarding.VerifyOtpViewModel
import com.example.coach.feature.onboarding.WelcomeContract
import com.example.coach.feature.onboarding.WelcomeScreen
import com.example.coach.feature.onboarding.WelcomeViewModel
import com.example.coach.feature.queries.QueriesContract
import com.example.coach.feature.queries.QueriesScreen
import com.example.coach.feature.queries.QueriesViewModel
import com.example.coach.feature.sendinterest.SendInterestContract
import com.example.coach.feature.sendinterest.SendInterestScreen
import com.example.coach.feature.sendinterest.SendInterestViewModel
import com.example.coach.navigation.NavViewModel
import com.example.coach.navigation.Routes
import com.example.coach.navigation.isWorthShowing
import com.example.coach.navigation.openNotification
import com.example.coach.navigation.startStack
import io.ktor.client.HttpClient
import kmp.push.Push
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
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

            // A session can end on any screen, by choice or because it expired.
            LaunchedEffect(session) {
                session.signOuts.collect { reason ->
                    navViewModel.resetTo(Routes.Landing)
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
                                        navViewModel.resetTo(effect.session.startStack())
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
                                        navViewModel.resetTo(effect.session.startStack())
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
                            }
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
                                    VerifyOtpContract.Effect.MapsToVerificationSuccess -> {
                                        // Trim the completed verification steps right away so
                                        // back from Success can't re-enter the OTP/number forms.
                                        navViewModel.navigateTo(
                                            Routes.VerificationSuccess,
                                            popUpTo = Routes.Welcome
                                        )
                                    }
                                    is VerifyOtpContract.Effect.SessionUnresolved -> {
                                        navViewModel.resetTo(effect.session.startStack())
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
                    entry<Routes.VerificationSuccess> {
                        val successViewModel: VerificationSuccessViewModel = koinViewModel()
                        val state by successViewModel.state.collectAsState()

                        LaunchedEffect(successViewModel) {
                            successViewModel.effect.collect { effect ->
                                when (effect) {
                                    VerificationSuccessContract.Effect.NavigateToDashboard -> {
                                        // New accounts go on to the selfie, returning ones
                                        // that already have it go straight home.
                                        navViewModel.resetTo(session.state.value.startStack())
                                    }
                                }
                            }
                        }

                        VerificationSuccessScreen(
                            state = state,
                            onIntent = { intent ->
                                successViewModel.handleIntent(intent)
                            }
                        )
                    }
                    entry<Routes.SelfieCapture> {
                        val selfieViewModel: SelfieCaptureViewModel = koinViewModel()
                        val state by selfieViewModel.state.collectAsState()

                        LaunchedEffect(selfieViewModel) {
                            selfieViewModel.effect.collect { effect ->
                                when (effect) {
                                    SelfieCaptureContract.Effect.CompleteOnboarding -> {
                                        // Onboarding finished — the role-specific home becomes
                                        // the new root so back can't re-enter onboarding screens.
                                        navViewModel.resetTo(session.state.value.startStack())
                                    }
                                    SelfieCaptureContract.Effect.NavigateBack -> {
                                        navViewModel.pop()
                                    }
                                    SelfieCaptureContract.Effect.MapsToPermissions -> {
                                        // Handle permissions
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
                                    CoacheeHomeContract.Effect.NavigateToQueries -> {
                                        navViewModel.navigateTo(Routes.Queries())
                                    }
                                    CoacheeHomeContract.Effect.NavigateToSessions -> {
                                        navViewModel.navigateTo(Routes.Sessions)
                                    }
                                    CoacheeHomeContract.Effect.NavigateToWelcome -> {
                                        navViewModel.navigateTo(Routes.Welcome)
                                    }
                                    CoacheeHomeContract.Effect.NavigateToCoacheeProfile -> {
                                        navViewModel.navigateTo(Routes.CoacheeProfile)
                                    }
                                }
                            }
                        }

                        CoacheeHomeScreen(
                            state = state,
                            onIntent = { intent ->
                                coacheeHomeViewModel.handleIntent(intent)
                            }
                        )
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

                        LaunchedEffect(key) {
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
                                        navViewModel.navigateTo(Routes.BookSession(effect.coachId))
                                    }
                                    CoachDetailContract.Effect.NavigateToWelcome -> {
                                        navViewModel.navigateTo(Routes.Welcome)
                                    }
                                    is CoachDetailContract.Effect.NavigateToSendInterest -> {
                                        navViewModel.navigateTo(Routes.SendInterest(effect.coachId))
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
                                        navViewModel.navigateTo(Routes.CoachProfile)
                                    }
                                    CoachHomeContract.Effect.NavigateToQueries -> {
                                        navViewModel.navigateTo(Routes.Queries())
                                    }
                                    CoachHomeContract.Effect.NavigateToSessionHours -> {
                                        navViewModel.navigateTo(Routes.SessionHours)
                                    }
                                    CoachHomeContract.Effect.NavigateToSessions -> {
                                        navViewModel.navigateTo(Routes.Sessions)
                                    }
                                    is CoachHomeContract.Effect.NavigateToSession -> {
                                        navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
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

                        CoachHomeScreen(
                            state = state,
                            onIntent = { intent ->
                                coachHomeViewModel.handleIntent(intent)
                            }
                        )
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
                            }
                        )
                    }
                    entry<Routes.CoacheeProfile> {
                        val coacheeProfileViewModel: CoacheeProfileViewModel = koinViewModel()
                        val state by coacheeProfileViewModel.state.collectAsState()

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
                            }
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
                                        navViewModel.navigateTo(Routes.SessionHours)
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
                            sendInterestViewModel.handleIntent(SendInterestContract.Intent.Load(key.coachId))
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
                                        // Replace, don't push: the submitted form must not be
                                        // reachable via back (re-submit -> duplicate query).
                                        navViewModel.replaceTop(Routes.Queries())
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
                            queriesViewModel.handleIntent(QueriesContract.Intent.Load(key.threadId, key.rate))
                        }

                        DisposableEffect(state.selectedThread?.id) {
                            navViewModel.openThreadId = state.selectedThread?.id
                            onDispose { navViewModel.openThreadId = null }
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
                            }
                        )
                    }
                    entry<Routes.BookSession> { key ->
                        val bookSessionViewModel: BookSessionViewModel = koinViewModel()
                        val state by bookSessionViewModel.state.collectAsState()

                        LaunchedEffect(key) {
                            bookSessionViewModel.handleIntent(BookSessionContract.Intent.Load(key.coachId))
                        }

                        LaunchedEffect(bookSessionViewModel) {
                            bookSessionViewModel.effect.collect { effect ->
                                when (effect) {
                                    BookSessionContract.Effect.NavigateToSessions -> {
                                        // Replace, don't push: back must not return to the form of a session that is booked.
                                        navViewModel.replaceTop(Routes.Sessions)
                                    }
                                    BookSessionContract.Effect.NavigateBack -> {
                                        navViewModel.pop()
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
                    entry<Routes.Sessions> {
                        val sessionsViewModel: SessionsViewModel = koinViewModel()
                        val state by sessionsViewModel.state.collectAsState()

                        LaunchedEffect(sessionsViewModel) {
                            sessionsViewModel.effect.collect { effect ->
                                when (effect) {
                                    is SessionsContract.Effect.NavigateToSession -> {
                                        navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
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
                            }
                        )
                    }
                    entry<Routes.SessionDetail> { key ->
                        val sessionDetailViewModel: SessionDetailViewModel = koinViewModel()
                        val state by sessionDetailViewModel.state.collectAsState()

                        LaunchedEffect(key) {
                            sessionDetailViewModel.handleIntent(SessionDetailContract.Intent.Load(key.bookingId))
                        }

                        LaunchedEffect(sessionDetailViewModel) {
                            sessionDetailViewModel.effect.collect { effect ->
                                when (effect) {
                                    is SessionDetailContract.Effect.NavigateToChat -> {
                                        navViewModel.navigateTo(Routes.Queries(effect.threadId, effect.rate))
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
                    entry<Routes.SessionHours> {
                        val sessionHoursViewModel: SessionHoursViewModel = koinViewModel()
                        val state by sessionHoursViewModel.state.collectAsState()

                        LaunchedEffect(sessionHoursViewModel) {
                            sessionHoursViewModel.effect.collect { effect ->
                                when (effect) {
                                    SessionHoursContract.Effect.NavigateBack -> {
                                        navViewModel.pop()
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
    )
}
