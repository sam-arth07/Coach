package com.example.coach.feature.queries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.ChatDrafts
import com.example.coach.core.data.INBOX_SIZE
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CHAT_RETRY_MS = 5_000L
private const val SEARCH_DEBOUNCE_MS = 300L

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
    private val photoRepository: ProfileImageRepository,
    private val bookingRepository: BookingRepository,
    private val session: SessionManager,
    private val drafts: ChatDrafts
) : ViewModel() {

    private val _state = MutableStateFlow(QueriesContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<QueriesContract.Effect>()
    val effect = _effect.asSharedFlow()

    /** Cancelled and restarted on each [QueriesContract.Intent.Load] to avoid duplicate collectors. */
    private var loadJob: Job? = null

    /** Follows the open chat while this screen is showing. */
    private var chatJob: Job? = null

    private var searchJob: Job? = null

    /** Gets the [requested] chat. */
    private var requestJob: Job? = null

    /** Looks up the earlier review for the open rating dialog. */
    private var ratingJob: Job? = null
    private val photoRequestIds = RequestIds()
    private val takeBackRequestIds = RequestIds()

    /** The open chat as the repository last gave it. */
    private var received: List<QueryMessage> = emptyList()

    /**
     * Messages sent from the open chat, shown until [received] includes them.
     * Kept apart because a reply that crossed with one belongs above it, and
     * only [received] has the real order.
     */
    private var sent: List<QueryMessage> = emptyList()

    /** Goes up when a chat is closed: what is typed after that isn't the message that is being sent. */
    private var visit = 0

    /** The chat the screen was opened for, until it is open. */
    private var requested: Request? = null
    private var hasLoaded = false

    /** @param isFromRoute The screen was opened for it, instead of being open already. */
    private class Request(
        val threadId: String,
        val rate: Boolean = false,
        val draft: String = "",
        val rating: Int = 0,
        val isFromRoute: Boolean = false
    )

    fun handleIntent(intent: QueriesContract.Intent) {
        when (intent) {
            is QueriesContract.Intent.Load -> load(intent)
            is QueriesContract.Intent.OnChatRequested -> requestChat(intent.threadId)
            QueriesContract.Intent.OnRetryClicked -> {
                queriesRepository.refreshInbox()
                fetchRequested()
            }
            is QueriesContract.Intent.OnQueryChanged -> search(intent.query)
            is QueriesContract.Intent.OnThreadClicked -> openThread(intent.thread)
            QueriesContract.Intent.OnChatDismissed -> leaveChat()
            QueriesContract.Intent.OnHidden -> chatJob?.cancel()
            is QueriesContract.Intent.OnDraftChanged -> changeDraft(intent.text)
            is QueriesContract.Intent.OnPhotoPicked -> pickPhoto(intent.jpeg)
            QueriesContract.Intent.OnSendClicked -> send()
            is QueriesContract.Intent.RatingIntent -> handleRatingIntent(intent)
            is QueriesContract.Intent.TakeBackIntent -> handleTakeBackIntent(intent)
            is QueriesContract.Intent.LeaveIntent -> leaveFor(intent)
        }
    }

    private fun handleTakeBackIntent(intent: QueriesContract.Intent.TakeBackIntent) {
        when (intent) {
            is QueriesContract.Intent.OnTakeBackClicked ->
                _state.update { it.copy(takingBack = QueriesContract.TakingBack(intent.startsAtEpochMs, intent.messageId)) }
            QueriesContract.Intent.OnTakeBackConfirmed -> takeBack()
            QueriesContract.Intent.OnTakeBackDismissed ->
                _state.update { if (it.takingBack?.isSending == true) it else it.copy(takingBack = null) }
        }
    }

    private fun takeBack() {
        val threadId = _state.value.selectedThread?.id ?: return
        val suggestion = _state.value.takingBack?.takeIf { !it.isSending } ?: return
        val time = suggestion.startsAtEpochMs
        // The same time can be suggested again, in another message.
        val requestId = takeBackRequestIds.idFor(suggestion.messageId)
        _state.update { it.copy(takingBack = suggestion.copy(isSending = true)) }
        viewModelScope.launch {
            try {
                val message = queriesRepository.takeBackTime(threadId, time, requestId)
                takeBackRequestIds.confirm(requestId)
                showSent(message, threadId) { it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if ((e as? ApiException)?.isNotSuggested == true) {
                    _state.update { it.copy(closedSuggestions = it.closedSuggestions + suggestion.messageId) }
                    bookingRepository.refresh()
                    _effect.emit(QueriesContract.Effect.ShowSnackbar("This time was booked or taken back already"))
                } else {
                    showError(e, "Couldn't take the time back")
                }
            } finally {
                _state.update { it.copy(takingBack = null) }
            }
        }
    }

    private fun leaveFor(intent: QueriesContract.Intent.LeaveIntent) {
        val thread = _state.value.selectedThread
        val effect = when (intent) {
            QueriesContract.Intent.OnFindCoachClicked -> QueriesContract.Effect.NavigateToHome
            is QueriesContract.Intent.OnBookClicked ->
                thread?.let { QueriesContract.Effect.NavigateToBookSession(it.coachId, intent.startsAtEpochMs) }
            QueriesContract.Intent.OnSuggestTimeClicked ->
                thread?.let { QueriesContract.Effect.NavigateToSuggestTime(it.id, it.coachId, it.coacheeName) }
            QueriesContract.Intent.OnNotesClicked -> thread?.let(::notesOn)
            QueriesContract.Intent.OnPersonClicked ->
                thread?.let { if (_state.value.isCoachView) notesOn(it) else QueriesContract.Effect.NavigateToCoach(it.coachId) }
            QueriesContract.Intent.OnBackClicked -> QueriesContract.Effect.NavigateBack
        }
        effect?.let(::emit)
    }

    private fun notesOn(thread: QueryThread) =
        QueriesContract.Effect.NavigateToLearner(thread.id, thread.coacheeName, thread.accountDeleted)

    private fun handleRatingIntent(intent: QueriesContract.Intent.RatingIntent) {
        when (intent) {
            QueriesContract.Intent.OnRateNowClicked -> openRating()
            is QueriesContract.Intent.OnRatingChanged -> _state.update {
                it.copy(ratingValue = intent.rating)
            }
            is QueriesContract.Intent.OnRatingCommentChanged -> _state.update {
                it.copy(ratingComment = intent.comment)
            }
            QueriesContract.Intent.OnRatingSubmitted -> submitRating()
            QueriesContract.Intent.OnRatingDialogDismissed -> dismissRating()
        }
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private fun load(intent: QueriesContract.Intent.Load) {
        loadJob?.cancel()
        // The screen loads again when it is recreated. By then the chat may have been closed.
        if (!hasLoaded && intent.threadId != null) {
            requested = Request(intent.threadId, intent.rate, intent.draft, intent.rating, isFromRoute = true)
            // It can be newer than the inbox that is already here.
            queriesRepository.refreshInbox()
        }
        hasLoaded = true
        val isCoachView = session.activeRole == UserRole.COACH
        _state.update { it.withDrafts(drafts.all()).copy(isCoachView = isCoachView) }
        fetchRequested()
        // It stopped when another screen covered this one.
        _state.value.selectedThread?.let { followChat(it.id) }
        loadJob = viewModelScope.launch {
            queriesRepository.inbox(isCoachView).collect { inbox ->
                val loaded = inbox as? Inbox.Loaded
                val wasSaved = _state.value.isSaved
                _state.update {
                    val threads = loaded?.threads.orEmpty()
                    it.copy(
                        threads = threads,
                        // The other person may have deleted their account by now.
                        selectedThread = threads.firstOrNull { t -> t.id == it.selectedThread?.id }
                            ?: it.selectedThread,
                        isLoading = inbox == Inbox.Loading,
                        isSaved = loaded?.isSaved == true,
                        isOutOfDate = loaded?.isOutOfDate == true,
                        error = (inbox as? Inbox.Failed)?.message
                    )
                }
                openRequested()
                // Now it may not need the backend, or the backend is back.
                if (wasSaved && loaded?.isSaved == false) search(_state.value.query)
            }
        }
    }

    private fun emit(effect: QueriesContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    /** Back to where the chat was opened: this inbox, or the screen before it. */
    private fun leaveChat() {
        if (_state.value.isOnlyChat) emit(QueriesContract.Effect.NavigateBack) else closeChat()
    }

    private fun changeDraft(text: String) {
        _state.update { it.copy(draftMessage = text) }
        _state.value.selectedThread?.let { keepDraft(it.id, text) }
    }

    private fun keepDraft(threadId: String, text: String) {
        drafts.keep(threadId, text)
        _state.update { it.copy(drafts = drafts.all()) }
    }

    /** The open chat may also have been open on a screen above this one, which sent or changed its draft. */
    private fun QueriesContract.State.withDrafts(newest: Map<String, String>): QueriesContract.State {
        val open = selectedThread?.id
        val isChanged = open != null && newest[open] != drafts[open]
        return copy(drafts = newest, draftMessage = if (isChanged) newest[open].orEmpty() else draftMessage)
    }

    private fun requestChat(threadId: String) {
        if (_state.value.selectedThread?.id == threadId) return
        requested = Request(threadId)
        queriesRepository.refreshInbox()
        openRequested()
        if (requested != null) fetchRequested()
    }

    /** Opens the chat the screen was asked for, if it is in the inbox or was [fetched]. */
    private fun openRequested(fetched: QueryThread? = null) {
        val request = requested ?: return
        val thread = (_state.value.threads + listOfNotNull(fetched)).firstOrNull { it.id == request.threadId } ?: return
        val isFirstChat = _state.value.selectedThread == null
        openThread(thread)
        _state.update { it.copy(isOnlyChat = isFirstChat && request.isFromRoute, draftMessage = request.draft.ifBlank { it.draftMessage }) }
        if (request.rate) openRating(request.rating)
    }

    /** The inbox may be loading still, and never holds the oldest chats. */
    private fun fetchRequested() {
        val request = requested ?: return
        requestJob?.cancel()
        requestJob = viewModelScope.launch {
            try {
                val thread = queriesRepository.thread(request.threadId)
                if (requested === request) openRequested(thread)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The inbox can still open it. While that fails too, the screen says so.
                val inbox = _state.first { !it.isLoading && it.error == null }.threads
                val isMissing = inbox.none { it.id == request.threadId }
                if (requested === request && isMissing) showError(e, "Couldn't open the chat")
            }
        }
    }

    /** What is in the inbox shows at once. The backend is only asked for what may be missing from it. */
    private fun search(query: String) {
        searchJob?.cancel()
        val name = query.trim()
        val isSearching = name.isNotEmpty() && _state.value.let { it.isSaved || it.threads.size >= INBOX_SIZE }
        _state.update { it.copy(query = query, isSearching = isSearching, isSearchFailed = false) }
        if (!isSearching) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            try {
                val found = queriesRepository.search(_state.value.isCoachView, name)
                _state.update { it.copy(found = found) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                // Said in the list, where it stays for as long as the name is there.
                _state.update { it.copy(isSearchFailed = true) }
            }
            _state.update { it.copy(isSearching = false) }
        }
    }

    private fun openThread(thread: QueryThread) {
        requested = null
        closeChat()
        _state.update {
            // Reading it doesn't bring an old chat into the inbox, so what was found has to change here.
            val found = it.found.map { t -> if (t.id == thread.id) t.copy(unread = false) else t }
            it.copy(
                selectedThread = thread,
                isChatLoading = true,
                found = found,
                draftMessage = drafts.all()[thread.id].orEmpty()
            )
        }
        followChat(thread.id)
    }

    private fun followChat(threadId: String) {
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            launch { followBookedTimes() }
            queriesRepository.messages(threadId)
                .retryWhen { cause, attempt ->
                    if (attempt == 0L) showError(cause, "Couldn't load messages")
                    delay(CHAT_RETRY_MS)
                    true
                }
                .collect {
                    received = it
                    showMessages()
                }
        }
    }

    /** Only while a suggestion is on screen, which is the only place that needs them. */
    private suspend fun followBookedTimes() {
        _state.first { it.messages.any { m -> m.suggestedStartsAtEpochMs != null } }
        bookingRepository.upcoming(_state.value.isCoachView).collect { result ->
            result.onSuccess { sessions ->
                _state.update {
                    val together = sessions.filter { s -> s.threadId == it.selectedThread?.id }
                    it.copy(bookedTimes = together.mapTo(mutableSetOf()) { s -> s.startsAtEpochMs })
                }
            }
        }
    }

    private fun closeChat() {
        visit++
        chatJob?.cancel()
        ratingJob?.cancel()
        closeRating()
        received = emptyList()
        sent = emptyList()
        _state.update {
            it.copy(
                selectedThread = null,
                messages = emptyList(),
                isChatLoading = false,
                draftMessage = "",
                photoDraft = null,
                bookedTimes = emptySet(),
                closedSuggestions = emptySet(),
                takingBack = null,
                isOnlyChat = false
            )
        }
    }

    private fun showMessages() {
        val receivedIds = received.map { it.id }.toSet()
        _state.update {
            it.copy(messages = received + sent.filter { m -> m.id !in receivedIds }, isChatLoading = false)
        }
    }

    private suspend fun showError(cause: Throwable, fallback: String) = _effect.emit(
        QueriesContract.Effect.ShowSnackbar(cause.message ?: fallback, CoachSnackbarType.Error)
    )

    /** The photo first, so that the text can say something about it. */
    private fun send() {
        val current = _state.value
        val thread = current.selectedThread ?: return
        if (!current.canSend) return
        val text = current.draftMessage.trim()
        val sentIn = visit
        val requestId = if (text.isEmpty()) "" else drafts.startSending(thread.id, text)
        _state.update { it.copy(isSending = true, drafts = drafts.all()) }
        viewModelScope.launch {
            val screen = coroutineContext
            // Leaving the chat ends this ViewModel, which must not take back what was sent.
            withContext(NonCancellable) {
                try {
                    current.photoDraft?.let { sendPhoto(thread.id, it, current.isCoachView) }
                    if (text.isNotEmpty()) sendText(thread.id, text, requestId) { screen.isActive && visit == sentIn }
                } catch (e: Exception) {
                    if (text.isNotEmpty()) restoreUnsent(thread.id, text)
                    if ((e as? ApiException)?.isAccountDeleted == true) queriesRepository.refreshInbox()
                    if (screen.isActive) {
                        showError(e, "Couldn't send message")
                    } else {
                        // Nobody follows the effects any more, and a photo takes long enough to leave meanwhile.
                        CoachSnackbarManager.show(
                            "Your message to ${current.nameOf(thread)} wasn't sent",
                            CoachSnackbarType.Error
                        )
                    }
                }
            }
            _state.update { it.copy(isSending = false) }
        }
    }

    /** It is typed in again, now if the chat was left and opened again, or else the next time. */
    private fun restoreUnsent(threadId: String, text: String) {
        drafts.finishSending(threadId, text, isSent = false)
        val kept = drafts.all()
        _state.update {
            val isEmpty = it.selectedThread?.id == threadId && it.draftMessage.isBlank()
            it.copy(drafts = kept, draftMessage = if (isEmpty) kept[threadId].orEmpty() else it.draftMessage)
        }
    }

    private fun QueriesContract.State.nameOf(thread: QueryThread) =
        if (isCoachView) thread.coacheeName.ifBlank { "your learner" } else thread.coachName.ifBlank { "your coach" }

    private suspend fun sendPhoto(threadId: String, photo: QueriesContract.PhotoDraft, isCoachView: Boolean) {
        val requestId = photoRequestIds.idFor(photo)
        val message = queriesRepository.sendPhoto(threadId, photoRepository.upload(photo.jpeg), isCoachView, requestId)
        photoRequestIds.confirm(requestId)
        showSent(message, threadId) { if (it.photoDraft == photo) it.copy(photoDraft = null) else it }
    }

    /** @param isSameVisit whether what is typed in the chat still begins with [text]. */
    private suspend fun sendText(threadId: String, text: String, requestId: String, isSameVisit: () -> Boolean) {
        val message = queriesRepository.sendMessage(threadId, text, _state.value.isCoachView, requestId)
        drafts.finishSending(threadId, text, isSent = true)
        if (isSameVisit()) {
            // Keep what was typed after it while it was on its way.
            val rest = _state.value.draftMessage.trimStart().removePrefix(text).trimStart()
            showSent(message, threadId) { it.copy(draftMessage = rest) }
            keepDraft(threadId, rest)
        } else {
            showSent(message, threadId) { it.copy(drafts = drafts.all()) }
        }
    }

    private fun showSent(
        message: QueryMessage,
        threadId: String,
        withoutDraft: (QueriesContract.State) -> QueriesContract.State
    ) {
        // Another chat may be open by now.
        if (_state.value.selectedThread?.id != threadId) return
        sent = sent + message
        _state.update(withoutDraft)
        showMessages()
    }

    private fun pickPhoto(jpeg: ByteArray?) = _state.update {
        if (it.isSending || it.selectedThread == null) {
            it
        } else {
            it.copy(
                photoDraft = jpeg?.let { bytes ->
                    QueriesContract.PhotoDraft(bytes)
                }
            )
        }
    }

    /** Fills in the earlier review first, because submitting replaces it. Only the [picked] rating, if any, is new. */
    private fun openRating(picked: Int = 0) {
        val thread = _state.value.selectedThread ?: return
        _state.update { it.copy(isRatingDialogOpen = true, isRatingLoading = true) }
        ratingJob = viewModelScope.launch {
            try {
                val earlier = reviewRepository.getMyReview(thread.coachId)
                _state.update {
                    it.copy(
                        isRatingLoading = false,
                        isEditingReview = earlier != null,
                        ratingValue = picked.takeIf { it > 0 } ?: earlier?.rating ?: 0,
                        ratingComment = earlier?.comment.orEmpty()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                closeRating()
                showError(e, "Couldn't open your review")
            }
        }
    }

    private fun dismissRating() {
        // While the review is on its way the dialog stays, and closes when it is in.
        if (_state.value.isSubmittingRating) return
        ratingJob?.cancel()
        closeRating()
    }

    private fun closeRating() {
        _state.update {
            it.copy(
                isRatingDialogOpen = false,
                isRatingLoading = false,
                isEditingReview = false,
                ratingValue = 0,
                ratingComment = "",
                isSubmittingRating = false
            )
        }
    }

    private fun submitRating() {
        val current = _state.value
        val thread = current.selectedThread ?: return
        if (current.ratingValue !in 1..5 || current.isRatingLoading) return
        _state.update { it.copy(isSubmittingRating = true) }
        viewModelScope.launch {
            try {
                reviewRepository.submitReview(
                    coachId = thread.coachId,
                    coacheeName = "You",
                    rating = current.ratingValue,
                    comment = current.ratingComment
                )
                closeRating()
                _effect.emit(
                    QueriesContract.Effect.ShowSnackbar(
                        message = if (current.isEditingReview) "Review updated" else "Thanks for rating!",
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
