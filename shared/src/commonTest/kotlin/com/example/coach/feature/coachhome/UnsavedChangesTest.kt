package com.example.coach.feature.coachhome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockProfileImageRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class UnsavedChangesTest {
    private val profiles = MockCoachProfileRepository()
    private val viewModel by lazy {
        EditCoachProfileViewModel(profiles, MockCoachRepository(profiles), MockProfileImageRepository())
    }
    private var timesLeft = 0

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open() {
        backgroundScope.launch {
            viewModel.effect.collect { if (it == EditCoachProfileContract.Effect.NavigateBack) timesLeft++ }
        }
        send(EditCoachProfileContract.Intent.Load(null))
    }

    private fun TestScope.send(intent: EditCoachProfileContract.Intent) {
        viewModel.handleIntent(intent)
        advanceUntilIdle()
        runCurrent()
    }

    @Test
    fun leavingAnUntouchedFormDoesNotAsk() = runTest {
        open()
        send(EditCoachProfileContract.Intent.OnBioChanged("typed"))
        assertTrue(viewModel.state.value.hasUnsavedChanges)
        send(EditCoachProfileContract.Intent.OnBioChanged(profiles.profile.value.bio))
        assertFalse(viewModel.state.value.hasUnsavedChanges)

        send(EditCoachProfileContract.Intent.OnBackClicked)
        assertEquals(1, timesLeft)
    }

    @Test
    fun leavingWithChangesAsksFirst() = runTest {
        open()
        // Typed, but "Add" wasn't tapped.
        send(EditCoachProfileContract.Intent.OnNewPackageNameChanged("Starter"))
        send(EditCoachProfileContract.Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)
        assertEquals(0, timesLeft)

        send(EditCoachProfileContract.Intent.OnDiscardDismissed)
        assertFalse(viewModel.state.value.isConfirmingDiscard)
        assertEquals("Starter", viewModel.state.value.newPackageName)

        send(EditCoachProfileContract.Intent.OnBackClicked)
        send(EditCoachProfileContract.Intent.OnDiscardConfirmed)
        assertEquals(1, timesLeft)
    }
}
