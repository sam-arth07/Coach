package com.example.coach.feature.reviews

import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.model.Review
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.FakeUserRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MyReviewsViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class FakeReviews : ReviewRepository {
        var review = Review("r1", "1", "Ravi", rating = 4, comment = "Patient", createdAtEpochMs = 0)
        var failure: Exception? = null
        var loadFailure: Exception? = null

        override suspend fun submitReview(coachId: String, coacheeName: String, rating: Int, comment: String) = review

        override suspend fun getMyReview(coachId: String): Review? = null

        override suspend fun getReviewsForCoach(coachId: String) = loadFailure?.let { throw it } ?: listOf(review)

        override suspend fun reply(review: Review, text: String) {
            failure?.let { throw it }
            this.review = review.copy(reply = text.ifEmpty { null })
        }
    }

    private val reviews = FakeReviews()
    private val viewModel by lazy { MyReviewsViewModel(reviews, FakeUserRepository()) }
    private val state get() = viewModel.state.value

    private fun TestScope.send(vararg intents: MyReviewsContract.Intent) = intents.forEach {
        viewModel.handleIntent(it)
        runCurrent()
    }

    private fun TestScope.write(text: String) {
        send(
            MyReviewsContract.Intent.Load,
            MyReviewsContract.Intent.OnAnswerClicked(reviews.review),
            MyReviewsContract.Intent.OnReplyChanged(text)
        )
    }

    @Test
    fun anAnswerIsSavedAndCanBeTakenBack() = runTest {
        write(" Thank you! ")
        send(MyReviewsContract.Intent.OnReplySaved)
        assertNull(state.answering)
        assertEquals("Thank you!", state.reviews?.single()?.reply)
        assertEquals("Thank you!", reviews.review.reply)

        write("")
        send(MyReviewsContract.Intent.OnReplySaved)
        assertNull(state.reviews?.single()?.reply)
        assertNull(reviews.review.reply)
    }

    @Test
    fun aFailureKeepsWhatWasWritten() = runTest {
        reviews.failure = ApiException("offline")
        write("Thank you!")
        send(MyReviewsContract.Intent.OnReplySaved)

        assertEquals("offline", state.replyError)
        assertEquals("Thank you!", state.reply)
        assertFalse(state.isSaving)
    }

    @Test
    fun aReviewThatChangedMeanwhileIsShownAgain() = runTest {
        write("Thank you!")
        reviews.review = reviews.review.copy(rating = 1, comment = "Never on time")
        reviews.failure = ApiException("changed", code = "REVIEW_CHANGED", httpStatus = 409)
        send(MyReviewsContract.Intent.OnReplySaved)

        assertEquals("Never on time", state.answering?.comment)
        assertEquals("Never on time", state.reviews?.single()?.comment)
        assertEquals("Thank you!", state.reply)
        assertNotNull(state.replyError)
    }

    @Test
    fun aRefreshThatFailsKeepsTheList() = runTest {
        reviews.loadFailure = ApiException("offline")
        send(MyReviewsContract.Intent.Load)
        assertEquals("offline", state.error)

        reviews.loadFailure = null
        send(MyReviewsContract.Intent.Load)
        assertNull(state.error)

        reviews.loadFailure = ApiException("offline")
        send(MyReviewsContract.Intent.Load)
        assertNull(state.error)
        assertEquals(1, state.reviews?.size)
    }

    @Test
    fun aTapBesideTheDialogKeepsAnUnsavedAnswer() = runTest {
        write("Thank you!")
        send(MyReviewsContract.Intent.OnReplyDismissed)
        assertNotNull(state.answering)

        send(MyReviewsContract.Intent.OnReplyCancelled)
        assertNull(state.answering)
    }
}
