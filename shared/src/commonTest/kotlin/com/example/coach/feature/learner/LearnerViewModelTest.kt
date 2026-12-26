package com.example.coach.feature.learner

import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.model.Learner
import com.example.coach.core.model.ListedLearner
import com.example.coach.core.network.PagedResponse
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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LearnerViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeLearners : LearnerRepository {
        var learner = Learner(sessionsDone = 3, note = "Beginner")
        var failure: Exception? = null

        override suspend fun list(query: String, offset: Int, limit: Int) = PagedResponse<ListedLearner>(emptyList(), 0)

        override suspend fun get(threadId: String): Learner = failure?.let { throw it } ?: learner

        override suspend fun saveNote(threadId: String, text: String): Learner {
            failure?.let { throw it }
            learner = learner.copy(note = text)
            return learner
        }
    }

    private val learners = FakeLearners()
    private val viewModel by lazy { LearnerViewModel(learners) }
    private val effects = mutableListOf<LearnerContract.Effect>()

    private fun TestScope.send(vararg intents: LearnerContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(LearnerContract.Intent.Load("t1"))
    }

    @Test
    fun savesTheTrimmedNoteAndLeaves() = runTest {
        open()
        assertFalse(viewModel.state.value.canSave)
        send(LearnerContract.Intent.OnNoteChanged("Works on the backhand "), LearnerContract.Intent.OnSaveClicked)
        assertEquals("Works on the backhand", learners.learner.note)
        assertEquals(LearnerContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun comingBackShowsTheNewPracticeAndKeepsWhatWasWritten() = runTest {
        open()
        send(LearnerContract.Intent.OnNoteChanged("Works on"))
        learners.learner = learners.learner.copy(tasksToDo = 2)
        send(LearnerContract.Intent.Load("t1"))
        assertEquals(2, viewModel.state.value.learner?.tasksToDo)
        assertEquals("Works on", viewModel.state.value.note)
        assertTrue(viewModel.state.value.hasUnsavedChanges)
    }

    @Test
    fun practiceIsSummedUp() {
        assertEquals(
            listOf(null, "Practice: 2 to do", "Practice: 1 of 3 done", "Practice: all done"),
            listOf(practiceLabel(0, 0), practiceLabel(2, 0), practiceLabel(2, 1), practiceLabel(0, 3))
        )
    }

    @Test
    fun failedSaveKeepsWhatWasWritten() = runTest {
        open()
        learners.failure = IllegalStateException("offline")
        send(LearnerContract.Intent.OnNoteChanged("New"), LearnerContract.Intent.OnSaveClicked)
        assertEquals("New", viewModel.state.value.note)
        assertTrue(viewModel.state.value.canSave)
        assertEquals("offline", (effects.single() as LearnerContract.Effect.ShowSnackbar).message)
    }

    @Test
    fun leavingAsksOnlyWhenSomethingChanged() = runTest {
        open()
        send(LearnerContract.Intent.OnNoteChanged("New"), LearnerContract.Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)
        assertEquals(emptyList(), effects)

        send(
            LearnerContract.Intent.OnDiscardDismissed,
            LearnerContract.Intent.OnNoteChanged("Beginner"),
            LearnerContract.Intent.OnBackClicked
        )
        assertEquals<List<LearnerContract.Effect>>(listOf(LearnerContract.Effect.NavigateBack), effects)
    }

    @Test
    fun failedLoadCanBeRetried() = runTest {
        learners.failure = IllegalStateException("offline")
        open()
        assertEquals("offline", viewModel.state.value.error)
        learners.failure = null
        send(LearnerContract.Intent.OnRetryClicked)
        assertEquals("Beginner", viewModel.state.value.note)
    }
}
