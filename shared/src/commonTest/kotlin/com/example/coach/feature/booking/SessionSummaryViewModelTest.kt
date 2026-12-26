package com.example.coach.feature.booking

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
class SessionSummaryViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val bookings = FakeBookings(booking("b1", upcoming = false).copy(summary = "Serve"))
    private val viewModel by lazy { SessionSummaryViewModel(bookings) }
    private val effects = mutableListOf<SessionSummaryContract.Effect>()

    private fun saved() = bookings.all.value.single().summary

    private fun TestScope.send(vararg intents: SessionSummaryContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.open() {
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        send(SessionSummaryContract.Intent.Load("b1"))
    }

    @Test
    fun savesTheTrimmedSummaryAndLeaves() = runTest {
        open()
        assertFalse(viewModel.state.value.canSave)
        send(SessionSummaryContract.Intent.OnSummaryChanged("Backhand "), SessionSummaryContract.Intent.OnSaveClicked)
        assertEquals("Backhand", saved())
        assertEquals(SessionSummaryContract.Effect.NavigateBack, effects.last())
    }

    @Test
    fun practiceCanBeAddedRightAfterSaving() = runTest {
        open()
        send(SessionSummaryContract.Intent.OnSummaryChanged("Backhand"), SessionSummaryContract.Intent.OnSaveAndPractiseClicked)
        assertEquals("Backhand", saved())
        val threadId = bookings.all.value.single().threadId
        assertEquals(SessionSummaryContract.Effect.NavigateToPractice(threadId), effects.last())
    }

    @Test
    fun summaryCanBeRemoved() = runTest {
        open()
        send(SessionSummaryContract.Intent.OnSummaryChanged(""), SessionSummaryContract.Intent.OnSaveClicked)
        assertEquals("", saved())
        assertEquals("Summary removed", (effects.first() as SessionSummaryContract.Effect.ShowSnackbar).message)
    }

    @Test
    fun failedSaveKeepsWhatWasWritten() = runTest {
        open()
        bookings.failure = IllegalStateException("offline")
        send(SessionSummaryContract.Intent.OnSummaryChanged("New"), SessionSummaryContract.Intent.OnSaveClicked)
        assertEquals("New", viewModel.state.value.summary)
        assertTrue(viewModel.state.value.canSave)
        assertEquals("offline", (effects.single() as SessionSummaryContract.Effect.ShowSnackbar).message)

        send(SessionSummaryContract.Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)
    }
}
