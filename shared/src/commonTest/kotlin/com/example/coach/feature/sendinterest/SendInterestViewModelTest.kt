package com.example.coach.feature.sendinterest

import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.InterestRepository
import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.InterestRequest
import com.example.coach.core.network.ApiException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SendInterestViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeCoaches : CoachRepository by MockCoachRepository(MockCoachProfileRepository()) {
        var isOffline = false

        /** Says nothing about what they teach. */
        override suspend fun getCoachById(id: String): Coach {
            if (isOffline) error("offline")
            return Coach(
                id = id,
                name = "Asha",
                categoryIds = emptyList(),
                deliveryMode = DeliveryMode.BOTH,
                pricePerSession = 500,
                experienceYears = 1,
                bio = ""
            )
        }
    }

    private class PausedCoach : InterestRepository {
        val requestIds = mutableListOf<String>()

        override suspend fun submit(
            coachId: String,
            coachName: String,
            serviceName: String,
            message: String,
            consent: Boolean,
            requestId: String
        ): InterestRequest {
            requestIds += requestId
            throw ApiException("not accepting", code = "COACH_NOT_ACCEPTING", httpStatus = 409)
        }
    }

    private val coaches = FakeCoaches()
    private val interests = PausedCoach()
    private val viewModel by lazy { SendInterestViewModel(coaches, interests) }

    @Test
    fun failedLoadCanBeRetried() = runTest {
        coaches.isOffline = true
        viewModel.handleIntent(SendInterestContract.Intent.Load("c1"))
        advanceTimeBy(1_000)
        assertNotNull(viewModel.state.value.error)

        coaches.isOffline = false
        viewModel.handleIntent(SendInterestContract.Intent.OnRetryClicked)
        advanceTimeBy(1_000)
        assertNull(viewModel.state.value.error)
        assertEquals("Asha", viewModel.state.value.coachName)
    }

    @Test
    fun coachWithoutASubjectCanBeAskedAndAPauseIsExplained() = runTest {
        viewModel.handleIntent(SendInterestContract.Intent.Load("c1"))
        advanceTimeBy(1_000)
        viewModel.handleIntent(SendInterestContract.Intent.OnMessageChanged("Hi"))
        assertEquals(listOf(GENERAL_ENQUIRY), viewModel.state.value.availableServices)
        assertTrue(viewModel.state.value.canSubmit)

        val shown = async { viewModel.effect.first() as SendInterestContract.Effect.ShowSnackbar }
        runCurrent()
        viewModel.handleIntent(SendInterestContract.Intent.OnSubmitClicked)
        assertEquals("Asha isn't accepting new coachees right now", shown.await().message)
        assertEquals("Hi", viewModel.state.value.message)

        // The same request again, and then a different one.
        viewModel.handleIntent(SendInterestContract.Intent.OnSubmitClicked)
        runCurrent()
        viewModel.handleIntent(SendInterestContract.Intent.OnMessageChanged("Hello"))
        viewModel.handleIntent(SendInterestContract.Intent.OnSubmitClicked)
        runCurrent()
        val (first, retry, changed) = interests.requestIds
        assertEquals(first, retry)
        assertNotEquals(first, changed)
    }

    @Test
    fun aPreparedMessageIsNoLossUntilItIsChanged() = runTest {
        viewModel.handleIntent(SendInterestContract.Intent.Load("c1", draft = "Another time?"))
        advanceTimeBy(1_000)
        assertEquals("Another time?", viewModel.state.value.message)
        assertFalse(viewModel.state.value.shouldHandleBack)

        // Showing the form again doesn't undo a change.
        viewModel.handleIntent(SendInterestContract.Intent.OnMessageChanged("On Sunday?"))
        viewModel.handleIntent(SendInterestContract.Intent.Load("c1", draft = "Another time?"))
        assertEquals("On Sunday?", viewModel.state.value.message)
        assertTrue(viewModel.state.value.shouldHandleBack)
    }

    @Test
    fun leavingAsksFirstOnceSomethingIsWritten() = runTest {
        viewModel.handleIntent(SendInterestContract.Intent.Load("c1"))
        advanceTimeBy(1_000)
        viewModel.handleIntent(SendInterestContract.Intent.OnMessageChanged("Hi"))
        viewModel.handleIntent(SendInterestContract.Intent.OnBackClicked)
        assertTrue(viewModel.state.value.isConfirmingDiscard)

        val left = async { viewModel.effect.first() }
        viewModel.handleIntent(SendInterestContract.Intent.OnDiscardConfirmed)
        assertEquals(SendInterestContract.Effect.NavigateBack, left.await())
    }
}
