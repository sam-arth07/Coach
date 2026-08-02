package com.example.coach.feature.queries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.UserSessionRepository
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Queries inbox. Implements MVI — all inputs arrive through
 * [handleIntent]; UI state is exposed as [state] and one-shot events as [effect].
 *
 * Role awareness: [QueriesContract.State.isCoachView] is set once from the session
 * on [QueriesContract.Intent.Load] and never changes while the screen is open.
 */
class QueriesViewModel(
    private val queriesRepository: QueriesRepository,
    private val reviewRepository: ReviewRepository,
    private val session: UserSessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(QueriesContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<QueriesContract.Effect>()
    val effect = _effect.asSharedFlow()

    /** Cancelled and restarted on each [QueriesContract.Intent.Load] to avoid duplicate collectors. */
    private var loadJob: Job? = null

    fun handleIntent(intent: QueriesContract.Intent) {
        when (intent) {
            QueriesContract.Intent.Load -> load()
            is QueriesContract.Intent.OnThreadClicked -> openThread(intent.thread)
            QueriesContract.Intent.OnChatDismissed -> _state.update {
                it.copy(selectedThread = null, messages = emptyList(), draftMessage = "")
            }
            is QueriesContract.Intent.OnDraftChanged -> _state.update {
                it.copy(draftMessage = intent.text)
            }
            QueriesContract.Intent.OnSendClicked -> sendMessage()
            QueriesContract.Intent.OnRateNowClicked -> _state.update {
                it.copy(isRatingDialogOpen = true)
            }
            is QueriesContract.Intent.OnRatingChanged -> _state.update {
                it.copy(ratingValue = intent.rating)
            }
            is QueriesContract.Intent.OnRatingCommentChanged -> _state.update {
                it.copy(ratingComment = intent.comment)
            }
            QueriesContract.Intent.OnRatingSubmitted -> submitRating()
            QueriesContract.Intent.OnRatingDialogDismissed -> _state.update {
                it.copy(isRatingDialogOpen = false, ratingValue = 0, ratingComment = "")
            }
            QueriesContract.Intent.OnBackClicked -> viewModelScope.launch {
                _effect.emit(QueriesContract.Effect.NavigateBack)
            }
        }
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private fun load() {
        loadJob?.cancel()
        val isCoachView = session.activeRole.value == UserRole.COACH
        _state.update { it.copy(isCoachView = isCoachView, isLoading = true) }
        loadJob = viewModelScope.launch {
            queriesRepository.threads(isCoachView).collect { threads ->
                _state.update { it.copy(threads = threads, isLoading = false) }
            }
        }
    }

    private fun openThread(thread: com.example.coach.core.model.QueryThread) {
        _state.update {
            it.copy(selectedThread = thread, isChatLoading = true, messages = emptyList())
        }
        viewModelScope.launch {
            try {
                val messages = queriesRepository.getMessages(thread.id)
                _state.update { it.copy(messages = messages, isChatLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isChatLoading = false) }
                _effect.emit(
                    QueriesContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't load messages",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    private fun sendMessage() {
        val current = _state.value
        val thread = current.selectedThread ?: return
        val draft = current.draftMessage.trim()
        if (draft.isBlank()) return
        _state.update { it.copy(isSending = true) }
        viewModelScope.launch {
            try {
                val message = queriesRepository.sendMessage(
                    threadId = thread.id,
                    text = draft,
                    senderIsCoach = current.isCoachView
                )
                _state.update {
                    it.copy(
                        messages = it.messages + message,
                        draftMessage = "",
                        isSending = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isSending = false) }
                _effect.emit(
                    QueriesContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't send message",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    private fun submitRating() {
        val current = _state.value
        val thread = current.selectedThread ?: return
        if (current.ratingValue !in 1..5) return
        _state.update { it.copy(isSubmittingRating = true) }
        viewModelScope.launch {
            try {
                reviewRepository.submitReview(
                    coachId = thread.coachId,
                    coacheeName = "You",
                    rating = current.ratingValue,
                    comment = current.ratingComment
                )
                _state.update {
                    it.copy(
                        isRatingDialogOpen = false,
                        ratingValue = 0,
                        ratingComment = "",
                        isSubmittingRating = false
                    )
                }
                _effect.emit(
                    QueriesContract.Effect.ShowSnackbar(
                        message = "Thanks for rating!",
                        type = CoachSnackbarType.Success
                    )
                )
            } catch (e: Exception) {
                _state.update { it.copy(isSubmittingRating = false) }
                _effect.emit(
                    QueriesContract.Effect.ShowSnackbar(
                        message = e.message ?: "Couldn't submit rating",
                        type = CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
