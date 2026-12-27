package com.example.coach.feature.queries

import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.AccountCache
import com.example.coach.core.data.ChatDrafts
import com.example.coach.core.data.INBOX_SIZE
import com.example.coach.core.data.MockQueriesRepository
import com.example.coach.core.data.MockReviewRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.Review
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.FUTURE_MS
import com.example.coach.feature.booking.FakeBookings
import com.example.coach.feature.booking.HOUR_MS
import com.example.coach.feature.booking.booking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class QueriesViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeQueries : QueriesRepository by MockQueriesRepository() {
        val chats = mutableMapOf<String, MutableStateFlow<List<QueryMessage>>>()
        var isOffline = false
        var sending = CompletableDeferred<QueryMessage>()
        val requestIds = mutableListOf<String>()
        val inbox = MutableStateFlow(MockQueriesRepository().inbox(asCoach = false).value)
        var refreshCount = 0

        override fun inbox(asCoach: Boolean) = inbox

        /** Older than what the inbox holds. */
        var older = emptyList<QueryThread>()
        val searches = mutableListOf<String>()

        override suspend fun search(asCoach: Boolean, name: String): List<QueryThread> {
            searches += name
            if (isOffline) error("offline")
            return older.filter { it.coachName.contains(name, ignoreCase = true) }
        }

        override suspend fun thread(threadId: String): QueryThread = older.first { it.id == threadId }

        override fun refreshInbox() {
            refreshCount++
        }

        fun chat(threadId: String) = chats.getOrPut(threadId) { MutableStateFlow(emptyList()) }

        override fun messages(threadId: String): Flow<List<QueryMessage>> = flow {
            if (isOffline) error("offline")
            emitAll(chat(threadId))
        }

        override suspend fun sendMessage(
            threadId: String,
            text: String,
            senderIsCoach: Boolean,
            requestId: String
        ): QueryMessage {
            requestIds += requestId
            return sending.await()
        }

        val takenBack = mutableListOf<Long>()
        val takeBackRequestIds = mutableListOf<String>()
        var takeBackFailure: Exception? = null

        override suspend fun takeBackTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage {
            takeBackRequestIds += requestId
            takeBackFailure?.let { throw it }
            takenBack += startsAtEpochMs
            return QueryMessage("back", threadId, true, "", 0, withdrawnStartsAtEpochMs = startsAtEpochMs)
        }

        val photos = mutableListOf<String>()
        val photoRequestIds = mutableListOf<String>()
        var isPhotoRefused = false

        override suspend fun sendPhoto(
            threadId: String,
            photoRef: String,
            senderIsCoach: Boolean,
            requestId: String
        ): QueryMessage {
            photos += photoRef
            photoRequestIds += requestId
            if (isPhotoRefused) error("offline")
            return QueryMessage("photo-${photos.size}", threadId, senderIsCoach, "📷 Photo", 0, photoRef)
        }
    }

    private val bookings = FakeBookings()

    private class FakeReviews : ReviewRepository {
        private val mock = MockReviewRepository()
        var isOffline = false

        override suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String) =
            mock.submitReview(coachId, coacheeName, rating, comment)

        override suspend fun getMyReview(coachId: String) =
            if (isOffline) error("offline") else mock.getMyReview(coachId)

        override suspend fun getReviewsForCoach(coachId: String) = mock.getReviewsForCoach(coachId)

        override suspend fun reply(review: Review, text: String) = mock.reply(review, text)
    }

    private val queries = FakeQueries()
    private val reviews = FakeReviews()
    private val uploads = object : ProfileImageRepository {
        override suspend fun upload(bytes: ByteArray) = "ref-${bytes.first()}"
    }

    private val store = InMemorySessionStore()

    /** One per process, like in the app. */
    private var drafts: ChatDrafts? = null

    private fun TestScope.viewModel(): QueriesViewModel {
        val session = SessionManager(
            FakeAuthClient(AuthState.SignedIn("user-1", null)),
            FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE)),
            store,
            backgroundScope
        )
        runCurrent()
        return QueriesViewModel(
            queries, reviews, uploads, bookings, session,
            drafts ?: ChatDrafts(AccountCache(store, session)).also {
                drafts = it
            }
        )
    }

    private fun thread(id: String) = QueryThread(id, "c1", "Asha", "Ravi", "", 0)

    private fun message(id: String, threadId: String = "t1") = QueryMessage(id, threadId, false, "text of $id", 0)

    private fun QueriesViewModel.shownIds() = state.value.messages.map { it.id }

    @Test
    fun replyThatCrossedWithASentMessageGoesAboveIt() = runTest {
        val viewModel = viewModel()
        queries.chat("t1").value = listOf(message("m1"))
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()

        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello and more"))
        queries.sending.complete(message("m3"))
        runCurrent()
        assertEquals(listOf("m1", "m3"), viewModel.shownIds())
        assertEquals("and more", viewModel.state.value.draftMessage)

        queries.chat("t1").value = listOf(message("m1"), message("m2"), message("m3"))
        runCurrent()
        assertEquals(listOf("m1", "m2", "m3"), viewModel.shownIds())
    }

    @Test
    fun aPhotoIsSentBeforeTheTextAboutIt() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        assertFalse(viewModel.state.value.canSend)
        viewModel.handleIntent(QueriesContract.Intent.OnPhotoPicked(byteArrayOf(1)))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("My first try"))
        assertTrue(viewModel.state.value.canSend)
        assertTrue(queries.photos.isEmpty())

        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals(listOf("ref-1"), queries.photos)
        assertNull(viewModel.state.value.photoDraft)

        queries.sending.complete(message("m2"))
        runCurrent()
        assertEquals(listOf("photo-1", "m2"), viewModel.shownIds())
        assertEquals("", viewModel.state.value.draftMessage)
        assertFalse(viewModel.state.value.isSending)
    }

    @Test
    fun aPhotoThatFailedStaysAndIsSentAgainAsTheSameOne() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnPhotoPicked(byteArrayOf(1)))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("My first try"))
        queries.isPhotoRefused = true
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        // The text waits for the photo it is about.
        assertTrue(queries.requestIds.isEmpty())
        assertEquals("My first try", viewModel.state.value.draftMessage)
        assertTrue(viewModel.state.value.canSend)

        queries.isPhotoRefused = false
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged(""))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals(2, queries.photoRequestIds.size)
        assertEquals(1, queries.photoRequestIds.distinct().size)
        assertNull(viewModel.state.value.photoDraft)
    }

    @Test
    fun aPhotoIsNotCarriedIntoAnotherChat() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnPhotoPicked(byteArrayOf(1)))
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t2")))

        assertNull(viewModel.state.value.photoDraft)
    }

    @Test
    fun openChatClosesForWritingOnceTheOtherAccountIsDeleted() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(listOf(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.Load())
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        queries.sending.completeExceptionally(ApiException("gone", "ACCOUNT_DELETED", 409))
        runCurrent()
        assertEquals(1, queries.refreshCount)

        queries.inbox.value = Inbox.Loaded(listOf(thread("t1").copy(accountDeleted = true)))
        runCurrent()
        assertEquals(true, viewModel.state.value.selectedThread?.accountDeleted)
    }

    @Test
    fun messageSentFromAClosedChatDoesNotLandInTheNextOne() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("hello"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()

        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t2")))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("for t2"))
        queries.sending.complete(message("m1"))
        runCurrent()

        assertEquals(emptyList(), viewModel.shownIds())
        assertEquals("for t2", viewModel.state.value.draftMessage)
        assertFalse(viewModel.state.value.isSending)
    }

    @Test
    fun aPreparedMessageIsThereOnceTheChatOpens() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.Load("t1", draft = "Hi Ravi!"))
        queries.inbox.value = Inbox.Loaded(listOf(thread("t1"), thread("t2")))
        runCurrent()
        assertEquals("Hi Ravi!", viewModel.state.value.draftMessage)

        // Not into another chat, and not again after it was changed.
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("Hi"))
        viewModel.handleIntent(QueriesContract.Intent.Load("t1", draft = "Hi Ravi!"))
        runCurrent()
        assertEquals("Hi", viewModel.state.value.draftMessage)
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t2")))
        assertEquals("", viewModel.state.value.draftMessage)
    }

    @Test
    fun chatOpenedOnItsOwnLeavesTheScreen() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(listOf(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.Load("t1"))
        runCurrent()
        assertEquals("t1", viewModel.state.value.selectedThread?.id)

        val effects = mutableListOf<QueriesContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        runCurrent()
        viewModel.handleIntent(QueriesContract.Intent.OnBookClicked(FUTURE_MS))
        viewModel.handleIntent(QueriesContract.Intent.OnPersonClicked)
        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        runCurrent()
        assertEquals(
            listOf(
                QueriesContract.Effect.NavigateToBookSession("c1", FUTURE_MS),
                QueriesContract.Effect.NavigateToCoach("c1"),
                QueriesContract.Effect.NavigateBack
            ),
            effects
        )
    }

    @Test
    fun suggestedTimesTheLearnerHasBookedAreKnown() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(listOf(thread("t1")))
        queries.chat("t1").value = listOf(message("m1").copy(suggestedStartsAtEpochMs = FUTURE_MS))
        viewModel.handleIntent(QueriesContract.Intent.Load("t1"))
        runCurrent()
        assertEquals(emptySet(), viewModel.state.value.bookedTimes)

        bookings.all.value = listOf(booking("b1"), booking("b2", FUTURE_MS + HOUR_MS).copy(coachId = "c2", threadId = "t2"))
        runCurrent()
        assertEquals(setOf(FUTURE_MS), viewModel.state.value.bookedTimes)
    }

    @Test
    fun aSuggestedTimeIsTakenBackOnceTheCoachConfirms() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnTakeBackClicked(FUTURE_MS, "m1"))
        viewModel.handleIntent(QueriesContract.Intent.OnTakeBackDismissed)
        viewModel.handleIntent(QueriesContract.Intent.OnTakeBackConfirmed)
        runCurrent()
        assertEquals(emptyList(), queries.takenBack)

        // A failure closes the question, and another try is the same request.
        queries.takeBackFailure = ApiException("offline")
        repeat(2) {
            viewModel.handleIntent(QueriesContract.Intent.OnTakeBackClicked(FUTURE_MS, "m1"))
            viewModel.handleIntent(QueriesContract.Intent.OnTakeBackConfirmed)
            runCurrent()
            assertNull(viewModel.state.value.takingBack)
            queries.takeBackFailure = null
        }
        assertEquals(listOf(FUTURE_MS), queries.takenBack)
        assertEquals(1, queries.takeBackRequestIds.distinct().size)
        assertEquals("back", viewModel.shownIds().last())

        queries.takeBackFailure = ApiException("gone", code = "NOT_SUGGESTED", httpStatus = 409)
        viewModel.handleIntent(QueriesContract.Intent.OnTakeBackClicked(FUTURE_MS, "m9"))
        viewModel.handleIntent(QueriesContract.Intent.OnTakeBackConfirmed)
        runCurrent()
        assertEquals(setOf("m9"), viewModel.state.value.closedSuggestions)
        assertEquals(2, queries.takeBackRequestIds.distinct().size)
    }

    @Test
    fun chatIsNotFollowedWhileAnotherScreenCoversIt() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.Load())
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()
        viewModel.handleIntent(QueriesContract.Intent.OnHidden)
        runCurrent()
        assertEquals(0, queries.chat("t1").subscriptionCount.value)

        viewModel.handleIntent(QueriesContract.Intent.Load())
        runCurrent()
        assertEquals(1, queries.chat("t1").subscriptionCount.value)
    }

    @Test
    fun chatOpenedFromTheListLeadsBackToIt() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        assertEquals(null, viewModel.state.value.selectedThread)
    }

    @Test
    fun closedChatStopsFollowingItsThread() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()
        assertEquals(1, queries.chat("t1").subscriptionCount.value)

        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        runCurrent()

        assertEquals(0, queries.chat("t1").subscriptionCount.value)
        assertNull(viewModel.state.value.selectedThread)
    }

    @Test
    fun chatThatFailedToLoadSaysSoOnceAndThenRecovers() = runTest {
        val viewModel = viewModel()
        val effects = mutableListOf<QueriesContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        queries.isOffline = true
        queries.chat("t1").value = listOf(message("m1"))
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        advanceTimeBy(12_000)
        assertTrue(viewModel.state.value.isChatLoading)
        assertEquals(1, effects.size)

        queries.isOffline = false
        advanceTimeBy(6_000)

        assertEquals(listOf("m1"), viewModel.shownIds())
        assertFalse(viewModel.state.value.isChatLoading)
    }

    @Test
    fun retriedMessageKeepsItsIdAndTheSameWordsLaterGetANewOne() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        fun send() {
            viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
            viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
            // A second tap before the first is done does nothing.
            viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
            runCurrent()
        }
        send()
        queries.sending.completeExceptionally(IllegalStateException("response lost"))
        runCurrent()
        assertEquals("ok", viewModel.state.value.draftMessage)

        queries.sending = CompletableDeferred(message("m1"))
        send()
        send()

        val (lost, retry, later) = queries.requestIds
        assertEquals(3, queries.requestIds.size)
        assertEquals(lost, retry)
        assertNotEquals(retry, later)
    }

    @Test
    fun ratingAgainStartsFromTheEarlierReview() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnRateNowClicked)
        advanceTimeBy(1_000)
        assertFalse(viewModel.state.value.isEditingReview)
        viewModel.handleIntent(QueriesContract.Intent.OnRatingChanged(4))
        viewModel.handleIntent(QueriesContract.Intent.OnRatingCommentChanged("Patient"))
        viewModel.handleIntent(QueriesContract.Intent.OnRatingSubmitted)
        advanceTimeBy(1_000)
        assertFalse(viewModel.state.value.isRatingDialogOpen)

        viewModel.handleIntent(QueriesContract.Intent.OnRateNowClicked)
        assertTrue(viewModel.state.value.isRatingLoading)
        advanceTimeBy(1_000)

        val state = viewModel.state.value
        assertTrue(state.isEditingReview)
        assertEquals(4, state.ratingValue)
        assertEquals("Patient", state.ratingComment)
    }

    @Test
    fun closingTheRatingDialogWhileItLoadsKeepsItClosed() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnRateNowClicked)
        runCurrent()
        viewModel.handleIntent(QueriesContract.Intent.OnRatingDialogDismissed)
        advanceTimeBy(1_000)
        assertFalse(viewModel.state.value.isRatingDialogOpen)
        assertFalse(viewModel.state.value.isRatingLoading)
    }

    /** Rating anyway would replace a review the learner can't see. */
    @Test
    fun unknownEarlierReviewClosesTheDialogAndSaysSo() = runTest {
        val viewModel = viewModel()
        val effects = mutableListOf<QueriesContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        reviews.isOffline = true
        viewModel.handleIntent(QueriesContract.Intent.OnRateNowClicked)
        advanceTimeBy(1_000)
        assertFalse(viewModel.state.value.isRatingDialogOpen)
        assertEquals(1, effects.size)
    }

    @Test
    fun openedForAThreadShowsItsChatOnceAndTheRatingWithIt() = runTest {
        val viewModel = viewModel()
        val load = QueriesContract.Intent.Load("t1", rate = true)
        viewModel.handleIntent(load)
        runCurrent()
        assertEquals("t1", viewModel.state.value.selectedThread?.id)
        assertTrue(viewModel.state.value.isRatingDialogOpen)

        viewModel.handleIntent(QueriesContract.Intent.OnRatingDialogDismissed)
        // The screen was recreated, for example because the phone was turned.
        viewModel.handleIntent(load)
        runCurrent()
        assertFalse(viewModel.state.value.isRatingDialogOpen)
    }

    @Test
    fun aRatingPickedBeforeIsFilledInAlongWithTheEarlierComment() = runTest {
        reviews.submitReview("c1", MockQueriesRepository.SELF_COACHEE_NAME, 3, "Patient")
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.Load("t1", rate = true, rating = 5))
        advanceTimeBy(1_000)
        assertEquals(5, viewModel.state.value.ratingValue)
        assertEquals("Patient", viewModel.state.value.ratingComment)
    }

    @Test
    fun tappedNotificationOpensItsChatButLeavesADraftInThatChatAlone() = runTest {
        val viewModel = viewModel()
        viewModel.handleIntent(QueriesContract.Intent.Load())
        runCurrent()

        viewModel.handleIntent(QueriesContract.Intent.OnChatRequested("t1"))
        runCurrent()
        assertEquals("t1", viewModel.state.value.selectedThread?.id)

        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("half a reply"))
        viewModel.handleIntent(QueriesContract.Intent.OnChatRequested("t1"))
        runCurrent()
        assertEquals("half a reply", viewModel.state.value.draftMessage)
    }

    private fun TestScope.openChat(threadId: String, prepared: String = "") = viewModel().also {
        it.handleIntent(QueriesContract.Intent.Load(threadId, draft = prepared))
        runCurrent()
    }

    @Test
    fun whatWasTypedIsThereTheNextTime() = runTest {
        openChat("t1").handleIntent(QueriesContract.Intent.OnDraftChanged("half a reply"))
        val again = openChat("t1")
        assertEquals("half a reply", again.state.value.draftMessage)
        assertEquals(mapOf("t1" to "half a reply"), again.state.value.drafts)

        // One that comes with the screen is what they asked for now, and isn't kept until they change it.
        assertEquals("prepared", openChat("t1", "prepared").state.value.draftMessage)

        again.handleIntent(QueriesContract.Intent.OnDraftChanged(" "))
        assertEquals("", openChat("t1").state.value.draftMessage)
    }

    @Test
    fun aDraftThatWasSentOnAnotherScreenIsGoneFromTheOneBelow() = runTest {
        val below = openChat("t1")
        below.handleIntent(QueriesContract.Intent.OnDraftChanged("abc"))
        val above = openChat("t1")
        above.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        below.handleIntent(QueriesContract.Intent.Load("t1"))
        assertEquals("", below.state.value.draftMessage)

        // One that was prepared and not touched isn't stored, and stays.
        val prepared = openChat("t1", "prepared")
        prepared.handleIntent(QueriesContract.Intent.Load("t1", draft = "prepared"))
        assertEquals("prepared", prepared.state.value.draftMessage)
    }

    @Test
    fun draftGoesOnceItIsSentAndComesBackIfThatFails() = runTest {
        val viewModel = openChat("t1")
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals("", openChat("t1").state.value.draftMessage)

        queries.sending.completeExceptionally(IllegalStateException("offline"))
        runCurrent()
        assertEquals("ok", openChat("t1").state.value.draftMessage)

        queries.sending = CompletableDeferred()
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok and"))
        runCurrent()
        queries.sending.complete(message("m1"))
        runCurrent()
        assertEquals("and", viewModel.state.value.draftMessage)
        assertEquals("and", openChat("t1").state.value.draftMessage)
    }

    /** Sends "ok" from the list of chats, then leaves the chat and opens it again before the answer. */
    private fun TestScope.reopenWhileSending() = viewModel().also {
        it.handleIntent(QueriesContract.Intent.Load())
        runCurrent()
        it.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        it.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
        it.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        it.handleIntent(QueriesContract.Intent.OnChatDismissed)
        assertEquals(emptyMap(), it.state.value.drafts)
        it.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        runCurrent()
        assertEquals("", it.state.value.draftMessage)
    }

    @Test
    fun messageThatFailsComesBackInAChatThatWasOpenedAgain() = runTest {
        val viewModel = reopenWhileSending()
        queries.sending.completeExceptionally(IllegalStateException("offline"))
        runCurrent()
        assertEquals("ok", viewModel.state.value.draftMessage)
        assertEquals("ok", openChat("t1").state.value.draftMessage)
    }

    @Test
    fun whatIsTypedAfterOpeningAChatAgainIsLeftAlone() = runTest {
        for (isSent in listOf(true, false)) {
            queries.sending = CompletableDeferred()
            val viewModel = reopenWhileSending()
            viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok, Tuesday works"))
            if (isSent) queries.sending.complete(message("m1")) else queries.sending.completeExceptionally(IllegalStateException())
            runCurrent()
            assertEquals("ok, Tuesday works", viewModel.state.value.draftMessage)
            assertEquals("ok, Tuesday works", openChat("t1").state.value.draftMessage)
        }
    }

    @Test
    fun messageOnItsWaySurvivesClosingTheApp() = runTest {
        reopenWhileSending().handleIntent(QueriesContract.Intent.OnDraftChanged(""))
        drafts = null
        assertEquals("ok", openChat("t1").state.value.draftMessage)
    }

    @Test
    fun messageThatIsSentAgainAfterClosingTheAppIsTheSameOne() = runTest {
        reopenWhileSending()
        drafts = null
        queries.sending = CompletableDeferred(message("m1"))
        val viewModel = openChat("t1")
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals(2, queries.requestIds.size)
        assertEquals(1, queries.requestIds.distinct().size)

        // It arrived, so the same words are a new message.
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals(2, queries.requestIds.distinct().size)
    }

    @Test
    fun messageThatWasGivenUpIsANewOneLater() = runTest {
        val viewModel = openChat("t1")
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
        queries.sending.completeExceptionally(IllegalStateException("offline"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged(""))
        viewModel.handleIntent(QueriesContract.Intent.OnDraftChanged("ok"))
        viewModel.handleIntent(QueriesContract.Intent.OnSendClicked)
        runCurrent()
        assertEquals(2, queries.requestIds.distinct().size)
    }

    @Test
    fun chatThatIsTooOldForTheInboxOpensToo() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(listOf(thread("t1")))
        queries.older = listOf(thread("old"))
        viewModel.handleIntent(QueriesContract.Intent.Load("old"))
        runCurrent()
        assertEquals("old", viewModel.state.value.selectedThread?.id)
        assertTrue(viewModel.state.value.isOnlyChat)

        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(thread("t1")))
        viewModel.handleIntent(QueriesContract.Intent.OnChatRequested("old"))
        runCurrent()
        assertEquals("old", viewModel.state.value.selectedThread?.id)
    }

    @Test
    fun chatThatCannotBeOpenedSaysSo() = runTest {
        val viewModel = viewModel()
        val effects = mutableListOf<QueriesContract.Effect>()
        backgroundScope.launch { viewModel.effect.collect { effects += it } }
        queries.inbox.value = Inbox.Loading
        viewModel.handleIntent(QueriesContract.Intent.Load("gone"))
        runCurrent()
        // The inbox may still have it.
        assertEquals(0, effects.size)

        queries.inbox.value = Inbox.Loaded(listOf(thread("t1")))
        runCurrent()
        assertNull(viewModel.state.value.selectedThread)
        assertEquals(1, effects.size)
    }

    private fun QueriesViewModel.searchFor(name: String) = handleIntent(QueriesContract.Intent.OnQueryChanged(name))

    private fun QueriesViewModel.shownNames() = state.value.shownThreads.map { it.coachName }

    @Test
    fun aShortInboxIsSearchedOnThePhone() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(listOf("Asha", "Ravi", "Natasha").map { thread(it).copy(coachName = it) })
        viewModel.handleIntent(QueriesContract.Intent.Load())
        runCurrent()
        assertFalse(viewModel.state.value.canSearch)

        viewModel.searchFor(" ASHA ")
        assertEquals(listOf("Asha", "Natasha"), viewModel.shownNames())
        // The field stays while something is typed, even if nothing matches.
        viewModel.searchFor("x")
        assertTrue(viewModel.state.value.canSearch)
        assertEquals(emptyList(), viewModel.shownNames())
        advanceTimeBy(1_000)
        assertEquals(emptyList(), queries.searches)

        viewModel.searchFor("")
        assertEquals(3, viewModel.shownNames().size)
    }

    @Test
    fun aFullInboxIsSearchedOnTheBackendToo() = runTest {
        val viewModel = viewModel()
        queries.inbox.value = Inbox.Loaded(List(INBOX_SIZE) { thread("t$it").copy(coachName = "Coach $it") })
        queries.older = listOf(thread("t7").copy(coachName = "Coach 7"), thread("old").copy(coachName = "Old coach 7", unread = true))
        viewModel.handleIntent(QueriesContract.Intent.Load())
        runCurrent()
        assertTrue(viewModel.state.value.canSearch)

        viewModel.searchFor("coach")
        viewModel.searchFor("coach 7")
        assertTrue(viewModel.state.value.isSearching)
        assertEquals(11, viewModel.shownNames().size)
        advanceTimeBy(1_000)
        assertEquals(listOf("coach 7"), queries.searches)
        assertEquals(12, viewModel.shownNames().size)
        assertFalse(viewModel.state.value.isSearching)

        viewModel.handleIntent(QueriesContract.Intent.OnThreadClicked(viewModel.state.value.shownThreads.last()))
        viewModel.handleIntent(QueriesContract.Intent.OnChatDismissed)
        assertFalse(viewModel.state.value.shownThreads.last().unread)

        queries.isOffline = true
        viewModel.searchFor("coach 8")
        advanceTimeBy(1_000)
        assertFalse(viewModel.state.value.isSearching)
        assertTrue(viewModel.state.value.isSearchFailed)
        assertEquals(11, viewModel.shownNames().size)
    }

    @Test
    fun chatsFromEarlierAreNotTakenForAllOfThem() = runTest {
        val viewModel = viewModel()
        val asha = thread("a").copy(coachName = "Asha")
        queries.inbox.value = Inbox.Loaded(listOf(asha), isSaved = true)
        queries.isOffline = true
        viewModel.handleIntent(QueriesContract.Intent.Load())
        runCurrent()

        viewModel.searchFor("ravi")
        advanceTimeBy(1_000)
        assertEquals(listOf("ravi"), queries.searches)
        assertTrue(viewModel.state.value.isSearchFailed)

        queries.inbox.value = Inbox.Loaded(listOf(asha, thread("r").copy(coachName = "Ravi")))
        runCurrent()
        assertFalse(viewModel.state.value.isSearchFailed)
        assertEquals(listOf("Ravi"), viewModel.shownNames())
    }
}
