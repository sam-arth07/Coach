package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.model.CoacheeProfile
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.feature.coacheehome.CoacheeProfileContract.Intent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoacheeProfileViewModelTest {
    private val profiles = MockCoacheeProfileRepository()
    private var upload = CompletableDeferred<String>()
    private val images = object : ProfileImageRepository {
        override suspend fun upload(bytes: ByteArray) = upload.await()
    }
    private lateinit var viewModel: CoacheeProfileViewModel
    private var timesLeft = 0

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.open() {
        // Spaces around a saved name are not a change of their own.
        profiles.update(CoacheeProfile(name = "Asha ", photoRef = "old", location = "Delhi"))
        val session = SessionManager(FakeAuthClient(), FakeUserRepository(), InMemorySessionStore(), backgroundScope)
        viewModel = CoacheeProfileViewModel(profiles, images, session)
        backgroundScope.launch {
            viewModel.effect.collect { if (it == CoacheeProfileContract.Effect.NavigateBack) timesLeft++ }
        }
        send(Intent.Load)
    }

    private fun TestScope.send(intent: Intent) {
        viewModel.handleIntent(intent)
        advanceTimeBy(1_000)
    }

    @Test
    fun untouchedFormLeavesWithoutAskingAndHasNothingToSave() = runTest {
        open()
        assertFalse(viewModel.state.value.canSave)
        send(Intent.OnBackClicked)
        assertEquals(1, timesLeft)
    }

    @Test
    fun leavingWithChangesAsksFirst() = runTest {
        open()
        send(Intent.OnLocationChanged("Mumbai"))
        send(Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)
        assertEquals(0, timesLeft)

        send(Intent.OnDiscardConfirmed)
        assertEquals(1, timesLeft)
        assertEquals("Delhi", profiles.profile.value.location)
    }

    @Test
    fun aGoalIsSavedWithTheProfileAndCanBeRemoved() = runTest {
        open()
        send(Intent.OnGoalChanged(" Run 10 km "))
        send(Intent.OnSaveClicked)
        assertEquals("Run 10 km", profiles.profile.value.goal)
        assertFalse(viewModel.state.value.hasUnsavedChanges)

        send(Intent.OnGoalChanged(""))
        send(Intent.OnSaveClicked)
        assertEquals("", profiles.profile.value.goal)
        assertEquals("Delhi", profiles.profile.value.location)
    }

    @Test
    fun newPhotoIsKeptOnSaveAndNotBeforeItIsUploaded() = runTest {
        open()
        send(Intent.OnPhotoPicked(ByteArray(1)))
        assertTrue(viewModel.state.value.hasUnsavedChanges)
        assertFalse(viewModel.state.value.canSave)

        upload.complete("new")
        advanceTimeBy(1_000)
        assertEquals("old", profiles.profile.value.photoRef)

        send(Intent.OnSaveClicked)
        assertEquals(CoacheeProfile("Asha", "new", "Delhi"), profiles.profile.value)
        assertFalse(viewModel.state.value.hasUnsavedChanges)
        assertEquals(0, timesLeft, "it is a tab, so it stays open")
    }

    @Test
    fun failedUploadKeepsTheOldPhoto() = runTest {
        open()
        upload.completeExceptionally(IllegalStateException("offline"))
        send(Intent.OnPhotoPicked(ByteArray(1)))

        assertEquals("old", viewModel.state.value.photoRef)
        assertFalse(viewModel.state.value.hasUnsavedChanges)
    }
}
