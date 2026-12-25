package com.example.coach.feature.onboarding

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.UserRole
import com.example.coach.feature.onboarding.SelfieCaptureContract.Effect
import com.example.coach.feature.onboarding.SelfieCaptureContract.Intent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SelfieCaptureViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = InMemorySessionStore()
    private val coaches = MockCoachProfileRepository()
    private val images = object : ProfileImageRepository {
        var answer = CompletableDeferred("photo-1")
        override suspend fun upload(bytes: ByteArray): String = answer.await()
    }
    private val effects = mutableListOf<Effect>()
    private lateinit var session: SessionManager

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModel(role: UserRole): SelfieCaptureViewModel {
        val auth = FakeAuthClient()
        session = SessionManager(auth, FakeUserRepository(), store, backgroundScope)
        session.selectRole(role)
        auth.verifyOtp("424242")
        session.awaitSignedIn()
        val viewModel = SelfieCaptureViewModel(session, images, coaches, MockCoacheeProfileRepository())
        backgroundScope.launch { viewModel.effect.toList(effects) }
        runCurrent()
        return viewModel
    }

    /** The effects are collected in the background, which advanceUntilIdle doesn't wait for. */
    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.send(viewModel: SelfieCaptureViewModel, vararg intents: Intent) {
        intents.forEach { viewModel.handleIntent(it) }
        settle()
    }

    private val isOnboarded get() = (session.state.value as? SessionState.Active)?.account?.isOnboarded

    @Test
    fun aSavedPhotoIsCelebratedBeforeMovingOn() = runTest(dispatcher) {
        val viewModel = viewModel(UserRole.COACH)
        send(viewModel, Intent.OnImageCaptured(ByteArray(1)), Intent.OnConfirmCapturedImage)

        assertTrue(viewModel.state.value.isDone)
        assertEquals(false, isOnboarded, "the question about notifications would cover the celebration")
        assertEquals(true, store.load()?.isOnboarded, "closing the app now shouldn't ask for the photo again")
        assertEquals("photo-1", coaches.profile.value.photoRef)
        assertEquals(emptyList(), effects)

        send(viewModel, Intent.OnFinishClick)
        assertEquals<List<Effect>>(listOf(Effect.CompleteOnboarding(isCoach = true)), effects)
        assertEquals(true, isOnboarded)
    }

    @Test
    fun backFromTheCelebrationGoesOnInsteadOfAskingToLeave() = runTest(dispatcher) {
        val viewModel = viewModel(UserRole.COACHEE)
        send(viewModel, Intent.OnImageCaptured(ByteArray(1)), Intent.OnConfirmCapturedImage)
        send(viewModel, Intent.OnBackClick)

        assertFalse(viewModel.state.value.isConfirmingCancel)
        assertEquals<List<Effect>>(listOf(Effect.CompleteOnboarding(isCoach = false)), effects)
    }

    @Test
    fun aFailedUploadKeepsThePhotoForAnotherTry() = runTest(dispatcher) {
        images.answer = CompletableDeferred<String>().apply { completeExceptionally(IllegalStateException("Offline")) }
        val viewModel = viewModel(UserRole.COACHEE)
        send(viewModel, Intent.OnImageCaptured(ByteArray(1)), Intent.OnConfirmCapturedImage)

        assertEquals("Offline", assertIs<Effect.ShowSnackbar>(effects.single()).message)
        assertNotNull(viewModel.state.value.capturedPhotoBytes)
        assertFalse(viewModel.state.value.isLoading)

        images.answer = CompletableDeferred("photo-2")
        send(viewModel, Intent.OnConfirmCapturedImage)
        assertTrue(viewModel.state.value.isDone)
    }

    @Test
    fun leavingAsksFirstButNotDuringTheUpload() = runTest(dispatcher) {
        images.answer = CompletableDeferred()
        val viewModel = viewModel(UserRole.COACHEE)
        send(viewModel, Intent.OnBackClick)
        assertTrue(viewModel.state.value.isConfirmingCancel)
        send(viewModel, Intent.OnCancelDismissed, Intent.OnImageCaptured(ByteArray(1)), Intent.OnConfirmCapturedImage)

        send(viewModel, Intent.OnBackClick)
        assertFalse(viewModel.state.value.isConfirmingCancel)

        images.answer.complete("photo-1")
        settle()
        assertTrue(viewModel.state.value.isDone)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun leavingGoesBackOnceConfirmed() = runTest(dispatcher) {
        val viewModel = viewModel(UserRole.COACHEE)
        send(viewModel, Intent.OnBackClick, Intent.OnCancelConfirmed)
        assertEquals<List<Effect>>(listOf(Effect.NavigateBack), effects)
        assertEquals(false, isOnboarded)
    }
}
