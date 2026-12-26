package com.example.coach.feature.practice

import com.example.coach.core.model.OwnPracticeTask
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.signedInAs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeCardViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val practice = FakePractice()
    private lateinit var viewModel: PracticeCardViewModel

    private fun TestScope.openAs(role: UserRole) {
        viewModel = PracticeCardViewModel(practice, signedInAs(role))
        runCurrent()
    }

    private fun TestScope.send(intent: PracticeCardContract.Intent) {
        viewModel.handleIntent(intent)
        runCurrent()
    }

    /** With a check mark in front of those done. */
    private fun shown() = viewModel.state.value.items.map { (if (it.isDone) "✓ " else "") + it.task.text }

    @Test
    fun whatIsDoneKeepsItsPlaceUntilTheScreenIsShownAgain() = runTest {
        openAs(UserRole.COACHEE)
        send(PracticeCardContract.Intent.OnDoneChanged("1", true))
        assertEquals(listOf("✓ Scales", "Serve"), shown())
        practice.open.value += OwnPracticeTask("3", "t1", "Rhythm")
        runCurrent()
        assertEquals(listOf("✓ Scales", "Serve", "Rhythm"), shown())
        send(PracticeCardContract.Intent.OnShown)
        assertEquals(listOf("Serve", "Rhythm"), shown())
    }

    @Test
    fun tickingOffEverythingIsAllDone() = runTest {
        openAs(UserRole.COACHEE)
        send(PracticeCardContract.Intent.OnDoneChanged("1", true))
        send(PracticeCardContract.Intent.OnDoneChanged("2", true))
        assertTrue(viewModel.state.value.isAllDone)
    }

    @Test
    fun aFailedTickIsTakenBack() = runTest {
        openAs(UserRole.COACHEE)
        val effects = mutableListOf<PracticeCardContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        val gate = CompletableDeferred<Unit>()
        practice.gate = gate
        practice.failure = IllegalStateException("offline")
        send(PracticeCardContract.Intent.OnDoneChanged("1", true))
        assertEquals(listOf("✓ Scales", "Serve"), shown())
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("Scales", "Serve"), shown())
        assertEquals(listOf<PracticeCardContract.Effect>(PracticeCardContract.Effect.ShowSnackbar("offline")), effects)
    }

    @Test
    fun aCoachHasNone() = runTest {
        openAs(UserRole.COACH)
        assertTrue(shown().isEmpty())
    }
}
