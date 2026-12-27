package com.example.coach.feature.coacheehome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.data.MockSavedCoachRepository
import com.example.coach.core.data.MockUserRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.SessionPackage
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FUTURE_MS
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.signedInAs
import com.example.coach.feature.sendinterest.MAX_MESSAGE_LENGTH
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CoachDetailViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun comingBackAfterBookingShowsWhatIsStillFree() = runTest {
        val bookings = FakeBookings()
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            bookings,
            MockQueriesRepository(),
            MockUserRepository(),
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACHEE)
        )
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()
        assertEquals(FUTURE_MS, viewModel.state.value.freeTimes.first())

        bookings.freeTimes -= FUTURE_MS
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()

        assertEquals(FUTURE_MS + HOUR_MS, viewModel.state.value.freeTimes.first())
    }

    @Test
    fun aLearnerCanWaitForAFullyBookedCoach() = runTest {
        val bookings = FakeBookings()
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            bookings,
            MockQueriesRepository(),
            MockUserRepository(),
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACHEE)
        )
        suspend fun send(intent: CoachDetailContract.Intent) {
            viewModel.handleIntent(intent)
            advanceUntilIdle()
        }
        send(CoachDetailContract.Intent.Load("c1"))
        assertFalse(viewModel.state.value.canAskForAlert)

        bookings.freeTimes = emptyList()
        send(CoachDetailContract.Intent.Load("c1"))
        assertTrue(viewModel.state.value.canAskForAlert)
        assertFalse(viewModel.state.value.isAlertOn)

        send(CoachDetailContract.Intent.OnAlertClicked)
        assertTrue(viewModel.state.value.isAlertOn)
        assertEquals(setOf("c1"), bookings.alerts.toSet())

        // Told meanwhile, which turned it off.
        bookings.alerts.clear()
        send(CoachDetailContract.Intent.Load("c1"))
        assertFalse(viewModel.state.value.isAlertOn)
    }

    @Test
    fun messageOpensTheChatThatExistsAndTheFormOtherwise() = runTest {
        assertEquals(CoachDetailContract.Effect.NavigateToChat("t1"), messageFrom("c1"))
        assertEquals(CoachDetailContract.Effect.NavigateToSendInterest("c2"), messageFrom("c2"))
    }

    @Test
    fun askingForAPackageTypesTheMessageForThem() = runTest {
        val wanted = SessionPackage("Songwriting", hourlyPrice = 1200, monthlyPrice = 13_500)
        val ask = CoachDetailContract.Intent.OnMessageClicked(wanted)

        val chat = assertIs<CoachDetailContract.Effect.NavigateToChat>(messageFrom("c1", ask))
        assertEquals("t1", chat.threadId)
        assertTrue("\"Songwriting\" for ₹13,500 a month" in chat.draft, chat.draft)

        val long = ask.copy(wanted.copy(name = "A very long name ".repeat(20)))
        val form = assertIs<CoachDetailContract.Effect.NavigateToSendInterest>(messageFrom("c2", long))
        assertTrue(form.draft.endsWith("How do we start?"))
        assertTrue(form.draft.length <= MAX_MESSAGE_LENGTH, form.draft)
    }

    private suspend fun TestScope.messageFrom(
        coachId: String,
        intent: CoachDetailContract.Intent = CoachDetailContract.Intent.OnMessageClicked()
    ): CoachDetailContract.Effect {
        val inbox = MutableStateFlow<Inbox>(Inbox.Loaded(listOf(QueryThread("t1", "c1", "Asha", "Ravi", "", 0))))
        val queries = object : QueriesRepository by MockQueriesRepository() {
            override fun inbox(asCoach: Boolean) = inbox
        }
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            FakeBookings(),
            queries,
            MockUserRepository(),
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACHEE)
        )
        val effect = async { viewModel.effect.first() }
        viewModel.handleIntent(CoachDetailContract.Intent.Load(coachId))
        advanceUntilIdle()
        viewModel.handleIntent(intent)
        return effect.await()
    }

    @Test
    fun coachSeesTheirOwnPageAsItsOwnerAndCannotBook() = runTest {
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            FakeBookings(),
            MockQueriesRepository(),
            MockUserRepository(),
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACH)
        )
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()
        assertEquals(CoachDetailContract.Viewer.OWNER, viewModel.state.value.viewer)

        val effect = async { viewModel.effect.first() }
        viewModel.handleIntent(CoachDetailContract.Intent.OnBookClicked())
        assertIs<CoachDetailContract.Effect.ShowSnackbar>(effect.await())
    }

    @Test
    fun coachWhoCannotBeRecognisedYetCanTryAgain() = runTest {
        val users = FakeUserRepository().apply { isOffline = true }
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            MockReviewRepository(),
            FakeBookings(),
            MockQueriesRepository(),
            users,
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACH)
        )
        viewModel.handleIntent(CoachDetailContract.Intent.Load("1"))
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)

        users.isOffline = false
        viewModel.handleIntent(CoachDetailContract.Intent.Refresh)
        advanceUntilIdle()
        assertEquals(CoachDetailContract.Viewer.OWNER, viewModel.state.value.viewer)
    }

    @Test
    fun openingThePageAgainShowsANewAnswer() = runTest {
        val reviews = MockReviewRepository()
        val review = reviews.submitReview("c1", "Ravi", rating = 5, comment = "Patient")
        val viewModel = CoachDetailViewModel(
            MockCoachRepository(MockCoachProfileRepository()),
            reviews,
            FakeBookings(),
            MockQueriesRepository(),
            MockUserRepository(),
            MockSavedCoachRepository(),
            signedInAs(UserRole.COACHEE)
        )
        viewModel.handleIntent(CoachDetailContract.Intent.Load("c1"))
        advanceUntilIdle()

        reviews.reply(review, "Thank you!")
        viewModel.handleIntent(CoachDetailContract.Intent.Load("c1"))
        advanceUntilIdle()
        assertEquals("Thank you!", viewModel.state.value.reviews.first { it.id == review.id }.reply)
    }
}
