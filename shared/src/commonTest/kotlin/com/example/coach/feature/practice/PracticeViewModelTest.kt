package com.example.coach.feature.practice

import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.signedInAs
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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val practice = FakePractice()
    private val effects = mutableListOf<PracticeContract.Effect>()
    private lateinit var viewModel: PracticeViewModel
    private val state get() = viewModel.state.value

    private fun TestScope.send(vararg intents: PracticeContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.openAs(role: UserRole) {
        viewModel = PracticeViewModel(practice, signedInAs(role))
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(PracticeContract.Intent.Load("t1"))
    }

    @Test
    fun coachAddsATaskBelowTheOthersToDo() = runTest {
        practice.tasks = practice.tasks.map { if (it.id == "2") it.copy(doneAtEpochMs = 1) else it }
        openAs(UserRole.COACH)
        assertFalse(state.canAdd)
        send(PracticeContract.Intent.OnDraftChanged(" Rhythm "), PracticeContract.Intent.OnAddClicked)
        assertEquals(listOf("Scales", "Rhythm", "Chords"), state.tasks.map { it.text })
        assertEquals("", state.draft)
    }

    @Test
    fun aTaskThatFailedToSendIsSentWithTheSameId() = runTest {
        openAs(UserRole.COACH)
        practice.failure = IllegalStateException("offline")
        send(PracticeContract.Intent.OnDraftChanged("Rhythm"), PracticeContract.Intent.OnAddClicked)
        assertEquals("Rhythm", state.draft)
        assertEquals(PracticeContract.Effect.ShowSnackbar("offline"), effects.single())
        practice.failure = null
        send(PracticeContract.Intent.OnAddClicked)
        send(PracticeContract.Intent.OnDraftChanged("Rhythm"), PracticeContract.Intent.OnAddClicked)
        val (first, retry, onPurpose) = practice.requestIds
        assertEquals(first, retry)
        assertTrue(onPurpose != first)
    }

    @Test
    fun coachIsAskedBeforeATaskOrADraftGoes() = runTest {
        openAs(UserRole.COACH)
        send(PracticeContract.Intent.OnRemoveClicked(state.tasks.first()))
        assertEquals(2, state.tasks.size)
        send(PracticeContract.Intent.OnRemoveConfirmed)
        assertEquals(listOf("Chords"), state.tasks.map { it.text })
        assertEquals(null, state.removing)

        send(PracticeContract.Intent.OnDraftChanged("Rhythm"), PracticeContract.Intent.OnBackClicked)
        assertTrue(state.isConfirmingDiscard)
        assertTrue(effects.isEmpty())
        send(PracticeContract.Intent.OnDiscardConfirmed)
        assertEquals(PracticeContract.Effect.NavigateBack, effects.single())
    }

    @Test
    fun tickingOffTheLastOneIsCelebrated() = runTest {
        openAs(UserRole.COACHEE)
        send(PracticeContract.Intent.OnDoneChanged("1", true))
        assertFalse(state.isCelebrating)
        send(PracticeContract.Intent.OnDoneChanged("2", true))
        assertTrue(state.isCelebrating)
        send(PracticeContract.Intent.OnDoneChanged("2", false))
        assertFalse(state.isCelebrating)
        assertEquals(listOf("Chords"), state.toDo.map { it.text })
    }

    @Test
    fun aTickShowsAtOnceAndGoesIfItFails() = runTest {
        openAs(UserRole.COACHEE)
        val gate = CompletableDeferred<Unit>()
        practice.gate = gate
        practice.failure = IllegalStateException("offline")
        send(PracticeContract.Intent.OnDoneChanged("1", true))
        assertEquals(listOf("Scales"), state.done.map { it.text })
        gate.complete(Unit)
        runCurrent()
        assertTrue(state.done.isEmpty())
        assertTrue(state.savingIds.isEmpty())
    }

    @Test
    fun nothingIsCelebratedWhileAnotherTickCanStillFail() = runTest {
        openAs(UserRole.COACHEE)
        val gate = CompletableDeferred<Unit>()
        practice.gate = gate
        send(PracticeContract.Intent.OnDoneChanged("1", true))
        practice.gate = null
        send(PracticeContract.Intent.OnDoneChanged("2", true))
        assertFalse(state.isCelebrating)
        practice.failure = IllegalStateException("offline")
        gate.complete(Unit)
        runCurrent()
        assertFalse(state.isCelebrating)
        assertEquals(listOf("Scales"), state.toDo.map { it.text })
    }

    @Test
    fun whatWasFetchedBeforeATickDoesNotUndoIt() = runTest {
        openAs(UserRole.COACHEE)
        val gate = CompletableDeferred<Unit>()
        practice.gate = gate
        send(PracticeContract.Intent.Load("t1"))
        practice.gate = null
        send(PracticeContract.Intent.OnDoneChanged("1", true))
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("Scales"), state.done.map { it.text })
    }
}
