package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.model.PastSummary
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone

internal const val MAX_REASON_LENGTH = 300

/** ViewModel for one session, implementing MVI via [SessionDetailContract]. */
class SessionDetailViewModel(
    private val bookingRepository: BookingRepository,
    private val learnerRepository: LearnerRepository,
    session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(
        SessionDetailContract.State(isCoachView = session.activeRole == UserRole.COACH)
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SessionDetailContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var bookingId: String? = null
    private var followJob: Job? = null
    private var learnerJob: Job? = null
    private var earlierJob: Job? = null

    fun handleIntent(intent: SessionDetailContract.Intent) {
        when (intent) {
            is SessionDetailContract.Intent.Load -> load(intent.bookingId)
            SessionDetailContract.Intent.OnRetryClicked -> bookingId?.let {
                follow(it)
                loadEarlier(it)
            }
            is SessionDetailContract.Intent.LeaveIntent -> handleLeaveIntent(intent)
            SessionDetailContract.Intent.OnCalendarAppMissing -> emit(
                SessionDetailContract.Effect.ShowSnackbar("There is no calendar app on this phone", CoachSnackbarType.Error)
            )
            is SessionDetailContract.Intent.OnLinkNotOpened ->
                emit(SessionDetailContract.Effect.ShowSnackbar("Couldn't open ${intent.name}", CoachSnackbarType.Error))
            is SessionDetailContract.Intent.CoachIntent -> handleCoachIntent(intent)
            is SessionDetailContract.Intent.CancelIntent -> handleCancelIntent(intent)
            is SessionDetailContract.Intent.NoteIntent -> handleNoteIntent(intent)
            SessionDetailContract.Intent.OnMoreEarlierClicked -> loadMoreEarlier()
            SessionDetailContract.Intent.OnBackClicked -> emit(SessionDetailContract.Effect.NavigateBack)
        }
    }

    private fun handleLeaveIntent(intent: SessionDetailContract.Intent.LeaveIntent) = leaveFor {
        when (intent) {
            SessionDetailContract.Intent.OnMessageClicked -> chat(it, rate = false)
            SessionDetailContract.Intent.OnRunningLateClicked ->
                SessionDetailContract.Effect.NavigateToChat(it.threadId, draft = it.runningLate(_state.value.isCoachView))
            SessionDetailContract.Intent.OnRateClicked -> chat(it, rate = true)
            SessionDetailContract.Intent.OnPracticeClicked -> SessionDetailContract.Effect.NavigateToPractice(it.threadId)
            SessionDetailContract.Intent.OnChangeTimeClicked -> {
                // Also offered to whoever was about to cancel.
                _state.update { state -> state.copy(isConfirmingCancel = false) }
                SessionDetailContract.Effect.NavigateToMoveSession(it.id)
            }
            is SessionDetailContract.Intent.OnBookAgainClicked ->
                SessionDetailContract.Effect.NavigateToBookSession(it.coachId, intent.startsAtEpochMs)
        }
    }

    private fun handleCoachIntent(intent: SessionDetailContract.Intent.CoachIntent) {
        when (intent) {
            SessionDetailContract.Intent.OnNotesClicked ->
                leaveFor { SessionDetailContract.Effect.NavigateToLearner(it.threadId, it.coacheeName) }
            SessionDetailContract.Intent.OnWelcomeClicked -> leaveFor {
                SessionDetailContract.Effect.NavigateToChat(it.threadId, draft = it.welcome(_state.value.learner?.goal.orEmpty()))
            }
            SessionDetailContract.Intent.OnSummaryClicked ->
                leaveFor { SessionDetailContract.Effect.NavigateToSummary(it.id) }
            SessionDetailContract.Intent.OnAddPlaceClicked -> emit(SessionDetailContract.Effect.NavigateToSessionHours)
            SessionDetailContract.Intent.OnSuggestTimeClicked ->
                leaveFor { SessionDetailContract.Effect.NavigateToSuggestTime(it.threadId, it.coachId, it.coacheeName) }
            SessionDetailContract.Intent.OnRemindToPayClicked -> leaveFor {
                SessionDetailContract.Effect.NavigateToChat(it.threadId, draft = it.paymentReminder(TimeZone.currentSystemDefault()))
            }
            is SessionDetailContract.Intent.OnPaidChanged -> setPaid(intent.paid)
        }
    }

    private fun handleCancelIntent(intent: SessionDetailContract.Intent.CancelIntent) {
        when (intent) {
            SessionDetailContract.Intent.OnCancelClicked -> _state.update { it.copy(isConfirmingCancel = true) }
            is SessionDetailContract.Intent.OnCancelReasonChanged ->
                _state.update { it.copy(cancelReason = intent.text.take(MAX_REASON_LENGTH)) }
            SessionDetailContract.Intent.OnCancelConfirmed -> cancel()
            SessionDetailContract.Intent.OnCancelDismissed ->
                _state.update { if (it.isCancelling) it else it.copy(isConfirmingCancel = false) }
        }
    }

    private fun handleNoteIntent(intent: SessionDetailContract.Intent.NoteIntent) {
        when (intent) {
            SessionDetailContract.Intent.OnChangeNoteClicked -> _state.update { it.copy(isEditingNote = true) }
            is SessionDetailContract.Intent.OnNoteChanged ->
                _state.update { it.copy(noteDraft = intent.text.take(MAX_NOTE_LENGTH)) }
            SessionDetailContract.Intent.OnNoteSaved -> saveNote()
            SessionDetailContract.Intent.OnNoteDismissed ->
                _state.update { if (it.isSavingNote) it else it.copy(isEditingNote = false) }
        }
    }

    private fun saveNote() {
        val s = _state.value
        val booking = s.booking?.takeIf { !s.isSavingNote } ?: return
        val note = s.noteText.trim()
        if (note == booking.note) {
            _state.update { it.copy(isEditingNote = false, noteDraft = null) }
            return
        }
        _state.update { it.copy(isSavingNote = true) }
        viewModelScope.launch {
            try {
                val saved = bookingRepository.setNote(booking.id, note)
                _state.update { it.copy(booking = saved, noteDraft = null) }
                val done = if (note.isEmpty()) "Note removed" else "${booking.coachFirstName.capitalized()} can see your note"
                _effect.emit(SessionDetailContract.Effect.ShowSnackbar(done, CoachSnackbarType.Success))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The session may have started or been cancelled. What they typed stays for another try.
                bookingRepository.refresh()
                _effect.emit(
                    SessionDetailContract.Effect.ShowSnackbar(e.message ?: "Couldn't save your note", CoachSnackbarType.Error)
                )
            } finally {
                _state.update { it.copy(isSavingNote = false, isEditingNote = false) }
            }
        }
    }

    private fun emit(effect: SessionDetailContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun leaveFor(screen: (Booking) -> SessionDetailContract.Effect) {
        _state.value.booking?.let { emit(screen(it)) }
    }

    private fun chat(booking: Booking, rate: Boolean) =
        SessionDetailContract.Effect.NavigateToChat(booking.threadId, rate)

    private fun load(id: String) {
        if (bookingId == id) {
            // Back from another screen or app. It may be the one where the coach edits the note.
            _state.value.booking?.let(::loadLearner)
            loadEarlier(id)
            // Or the one where the coach adds the link.
            bookingRepository.refresh()
            return
        }
        bookingId = id
        val saved = bookingRepository.savedUpcoming(_state.value.isCoachView).find { it.id == id }
        _state.update { it.copy(booking = saved) }
        follow(id)
        loadEarlier(id)
    }

    private fun follow(id: String) {
        followJob?.cancel()
        _state.update { it.copy(error = null) }
        followJob = viewModelScope.launch {
            bookingRepository.booking(id).collect { result ->
                result
                    .onSuccess { booking ->
                        _state.update { it.copy(booking = booking, error = null, isOutOfDate = false) }
                        if (_state.value.learner == null) loadLearner(booking)
                    }
                    .onFailure { e ->
                        _state.update {
                            if (it.booking != null) {
                                it.copy(isOutOfDate = true)
                            } else {
                                it.copy(error = e.message ?: "Couldn't load this session")
                            }
                        }
                    }
            }
        }
    }

    /** The page works without it, so a failure isn't shown. The next booking that arrives tries again. */
    private fun loadLearner(booking: Booking) {
        if (!_state.value.isCoachView || booking.accountDeleted || learnerJob?.isActive == true) return
        learnerJob = viewModelScope.launch {
            try {
                val learner = learnerRepository.get(booking.threadId)
                val isFirst = learner.sessionsDone == 0 && isNextTogether(booking)
                _state.update { it.copy(learner = learner, isFirstTogether = isFirst) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                // The button to the notes shows the error if it is still there.
            }
        }
    }

    /** A learner can book several weeks at once. */
    private suspend fun isNextTogether(booking: Booking): Boolean {
        val upcoming = bookingRepository.upcoming(asCoach = true).first().getOrNull()
            ?: bookingRepository.savedUpcoming(asCoach = true)
        return upcoming.none { it.threadId == booking.threadId && it.startsAtEpochMs < booking.startsAtEpochMs }
    }

    /** The page works without them, so a failure isn't shown. Opening the page again tries again. */
    private fun loadEarlier(id: String) {
        earlierJob?.cancel()
        _state.update { it.copy(isLoadingEarlier = false) }
        earlierJob = viewModelScope.launch {
            runCatching { bookingRepository.getEarlierSummaries(id, offset = 0) }.onSuccess { page ->
                _state.update {
                    // Those that "Show more" added stay, unless there are new ones in between.
                    val shown = if (page.total == it.earlierTotal) it.earlierSummaries else emptyList()
                    it.copy(earlierSummaries = (page.items + shown).distinctBy(PastSummary::bookingId), earlierTotal = page.total)
                }
            }
        }
    }

    private fun loadMoreEarlier() {
        val id = bookingId
        if (id == null || earlierJob?.isActive == true) return
        _state.update { it.copy(isLoadingEarlier = true) }
        earlierJob = viewModelScope.launch {
            try {
                val page = bookingRepository.getEarlierSummaries(id, offset = _state.value.earlierSummaries.size)
                _state.update {
                    it.copy(
                        earlierSummaries = (it.earlierSummaries + page.items).distinctBy(PastSummary::bookingId),
                        earlierTotal = page.total
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    SessionDetailContract.Effect.ShowSnackbar(e.message ?: "Couldn't load the summaries", CoachSnackbarType.Error)
                )
            }
            _state.update { it.copy(isLoadingEarlier = false) }
        }
    }

    /** Shows at once, and is taken back if saving it fails. */
    private fun setPaid(paid: Boolean) {
        val booking = _state.value.booking ?: return
        if (_state.value.savingPaid != null) return
        _state.update { it.copy(savingPaid = paid) }
        viewModelScope.launch {
            // The switch has moved already, so leaving the screen must not drop it.
            withContext(NonCancellable) {
                runCatching { bookingRepository.setPaid(booking.id, paid) }
                    .onSuccess { saved -> _state.update { it.copy(booking = saved) } }
                    .onFailure {
                        // Not an effect, because the coach may be on another screen by now.
                        val start = booking.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault())
                        CoachSnackbarManager.show("Couldn't save the payment for $start. Try again.", CoachSnackbarType.Error)
                    }
                _state.update { it.copy(savingPaid = null) }
            }
        }
    }

    private fun cancel() {
        val s = _state.value
        val booking = s.booking ?: return
        if (s.isCancelling) return
        _state.update { it.copy(isCancelling = true) }
        viewModelScope.launch {
            try {
                val cancelled = bookingRepository.cancel(booking.id, s.cancelReason.trim())
                _state.update { it.copy(booking = cancelled, isConfirmingCancel = false, cancelReason = "") }
                _effect.emit(SessionDetailContract.Effect.ShowSnackbar("Session cancelled", CoachSnackbarType.Success))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isConfirmingCancel = false) }
                // It may have started or been cancelled by the other side.
                bookingRepository.refresh()
                _effect.emit(
                    SessionDetailContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't cancel the session",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isCancelling = false) }
            }
        }
    }
}
