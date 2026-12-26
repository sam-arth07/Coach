package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.network.ApiException
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_NOTE_LENGTH = 500

/** ViewModel for booking a session, implementing MVI via [BookSessionContract]. */
class BookSessionViewModel(
    private val coachRepository: CoachRepository,
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _state = MutableStateFlow(BookSessionContract.State())
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the form while it is being
    // sent. The result then waits until the form is shown again.
    private val _effect = Channel<BookSessionContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val requestIds = RequestIds()
    private var loadedCoachId: String? = null

    /** The time the learner came with. */
    private var pickedTime: Long? = null

    fun handleIntent(intent: BookSessionContract.Intent) {
        when (intent) {
            is BookSessionContract.Intent.Load -> if (loadedCoachId != intent.coachId) {
                loadedCoachId = intent.coachId
                pickedTime = intent.startsAtEpochMs
                load(intent.coachId)
            }
            BookSessionContract.Intent.OnRetryClicked -> loadedCoachId?.let(::load)
            is BookSessionContract.Intent.OnDaySelected ->
                _state.update { it.copy(selectedDay = intent.day, selectedTime = null) }
            is BookSessionContract.Intent.OnTimeSelected ->
                _state.update { it.copy(selectedTime = intent.startsAtEpochMs, takenTime = null) }
            BookSessionContract.Intent.OnContinueClicked ->
                _state.update { it.copy(isReviewing = it.selectedTime != null) }
            is BookSessionContract.Intent.OnModeSelected -> _state.update { it.copy(deliveryMode = intent.mode) }
            is BookSessionContract.Intent.OnNoteChanged ->
                _state.update { it.copy(note = intent.text.take(MAX_NOTE_LENGTH)) }
            BookSessionContract.Intent.OnBookClicked -> book()
            BookSessionContract.Intent.OnBackClicked -> goBack()
            BookSessionContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                emit(BookSessionContract.Effect.NavigateBack)
            }
            BookSessionContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun emit(effect: BookSessionContract.Effect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun goBack() {
        val s = _state.value
        when {
            // The session may be booked already, so the answer decides where to go.
            s.isBooking -> Unit
            s.isReviewing -> _state.update { it.copy(isReviewing = false) }
            s.note.isNotBlank() -> _state.update { it.copy(isConfirmingDiscard = true) }
            else -> emit(BookSessionContract.Effect.NavigateBack)
        }
    }

    private fun load(coachId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val coach = coachRepository.getCoachById(coachId)
                    ?: throw ApiException("This coach is no longer listed", httpStatus = 404)
                val free = bookingRepository.getFreeTimes(coachId)
                _state.update {
                    it.copy(
                        isLoading = false,
                        coach = coach,
                        deliveryMode = coach.deliveryMode.takeIf { mode -> mode != DeliveryMode.BOTH }
                    ).withFreeTimes(free).withPickedTime()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load the free times") }
            }
        }
    }

    /** Goes on to the last step, unless someone else was faster. */
    private fun BookSessionContract.State.withPickedTime(): BookSessionContract.State {
        val time = pickedTime ?: return this
        val isFree = time in freeTimes
        return copy(
            selectedDay = time.dateIn(timeZone).takeIf { it in days } ?: selectedDay,
            selectedTime = time.takeIf { isFree },
            takenTime = time.takeUnless { isFree },
            isReviewing = isFree
        )
    }

    /** Stays on the selected day while it has a free time, and forgets a selected time that is gone. */
    private fun BookSessionContract.State.withFreeTimes(free: FreeTimes): BookSessionContract.State {
        val updated = copy(
            sessionMinutes = free.sessionMinutes ?: sessionMinutes,
            freeTimes = free.startsAtEpochMs,
            selectedTime = selectedTime.takeIf { it in free.startsAtEpochMs }
        )
        return updated.copy(selectedDay = selectedDay?.takeIf { it in updated.days } ?: updated.days.firstOrNull())
    }

    private fun book() {
        val s = _state.value
        if (!s.canBook) return
        val coach = checkNotNull(s.coach)
        val time = checkNotNull(s.selectedTime)
        val mode = checkNotNull(s.deliveryMode)
        val note = s.note.trim()
        val requestId = requestIds.idFor(Triple(time, mode, note))
        _state.update { it.copy(isBooking = true) }
        viewModelScope.launch {
            try {
                bookingRepository.book(coach.id, time, mode, note, requestId)
                requestIds.confirm(requestId)
                _effect.send(
                    BookSessionContract.Effect.ShowSnackbar(
                        "Booked: ${time.startLabel(s.timeZone)} with ${coach.name}",
                        CoachSnackbarType.Success
                    )
                )
                _effect.send(BookSessionContract.Effect.NavigateToSessions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isBooking = false) }
                onBookingFailed(e, coach.id, coach.name, time)
            }
        }
    }

    private suspend fun onBookingFailed(cause: Exception, coachId: String, coachName: String, time: Long) {
        val api = cause as? ApiException
        if (api?.isTimeTaken == true) {
            _state.update {
                it.copy(isReviewing = false, takenTime = time, selectedDay = time.dateIn(it.timeZone))
                    .withFreeTimes(FreeTimes(it.sessionMinutes, it.freeTimes - time))
            }
            // Others may be gone as well. If this fails, the next attempt finds out.
            runCatching { bookingRepository.getFreeTimes(coachId) }.onSuccess { free ->
                _state.update { it.withFreeTimes(free) }
            }
            return
        }
        _effect.send(
            BookSessionContract.Effect.ShowSnackbar(
                message = if (api?.isCoachNotAccepting == true) {
                    "$coachName isn't accepting new coachees right now"
                } else {
                    cause.message ?: "Couldn't book the session"
                },
                type = CoachSnackbarType.Error
            )
        )
    }
}
