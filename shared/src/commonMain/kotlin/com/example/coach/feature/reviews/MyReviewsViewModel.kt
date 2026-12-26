package com.example.coach.feature.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.data.UserRepository
import com.example.coach.core.model.Review
import com.example.coach.core.network.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the backend accepts. */
internal const val MAX_REVIEW_REPLY_LENGTH = 1000

/** ViewModel for a coach's own reviews, implementing MVI via [MyReviewsContract]. */
class MyReviewsViewModel(
    private val reviewRepository: ReviewRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MyReviewsContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<MyReviewsContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        load()
    }

    fun handleIntent(intent: MyReviewsContract.Intent) {
        when (intent) {
            MyReviewsContract.Intent.Load -> load()
            is MyReviewsContract.Intent.OnAnswerClicked -> _state.update {
                it.copy(answering = intent.review, reply = intent.review.reply.orEmpty(), replyError = null)
            }
            // A change made during a save would be lost when the dialog closes after it.
            is MyReviewsContract.Intent.OnReplyChanged ->
                _state.update { if (it.isSaving) it else it.copy(reply = intent.text.take(MAX_REVIEW_REPLY_LENGTH)) }
            MyReviewsContract.Intent.OnReplySaved -> save()
            MyReviewsContract.Intent.OnReplyCancelled -> if (!_state.value.isSaving) closeReply()
            // Easy to do by accident, so it must not lose what was written.
            MyReviewsContract.Intent.OnReplyDismissed -> _state.value.let {
                if (!it.isSaving && !it.hasUnsavedReply) closeReply()
            }
            MyReviewsContract.Intent.OnBackClicked ->
                viewModelScope.launch { _effect.emit(MyReviewsContract.Effect.NavigateBack) }
        }
    }

    private fun closeReply() = _state.update { it.copy(answering = null, reply = "", replyError = null) }

    private suspend fun fetch(): List<Review> = reviewRepository.getReviewsForCoach(userRepository.getId())

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val reviews = fetch()
                _state.update { it.copy(isLoading = false, reviews = reviews) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load your reviews") }
            }
        }
    }

    private fun save() {
        val s = _state.value
        val review = s.answering
        if (review == null || !s.canSave) return
        val text = s.reply.trim()
        _state.update { it.copy(isSaving = true, replyError = null) }
        viewModelScope.launch {
            try {
                reviewRepository.reply(review, text)
                val answered = review.copy(reply = text.ifEmpty { null })
                _state.update { it.copy(reviews = it.reviews.map { r -> if (r.id == review.id) answered else r }) }
                closeReply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showFailure(e, review)
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    /** The dialog stays open with what was written. */
    private suspend fun showFailure(cause: Exception, review: Review) {
        val isChanged = (cause as? ApiException)?.isReviewChanged == true
        val reviews = if (isChanged) runCatching { fetch() }.getOrNull() else null
        val changed = reviews?.find { it.id == review.id }
        _state.update {
            it.copy(
                reviews = reviews ?: it.reviews,
                answering = changed ?: review,
                replyError = when {
                    changed != null -> "The review has just changed. Read it again before you answer."
                    isChanged -> "The review has just changed. Check your connection and open it again."
                    else -> cause.message ?: "Couldn't save your answer"
                }
            )
        }
    }
}
