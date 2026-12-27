package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.network.ApiException
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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

    private var laterWeeksJob: Job? = null
    private var laterWeeksOf: Long? = null

    fun handleIntent(intent: BookSessionContract.Intent) {
        when (intent) {
            is BookSessionContract.Intent.Load -> open(intent)
            BookSessionContract.Intent.OnRetryClicked -> loadedCoachId?.let(::load)
            is BookSessionContract.Intent.OnDaySelected ->
                _state.update { it.copy(times = it.times.withDay(intent.day)) }
            is BookSessionContract.Intent.OnTimeSelected ->
                _state.update { it.copy(times = it.times.withTime(intent.startsAtEpochMs)) }
            BookSessionContract.Intent.OnContinueClicked -> {
                _state.update { it.copy(isReviewing = it.times.selectedTime != null) }
                loadLaterWeeks()
            }
            is BookSessionContract.Intent.OnWeekToggled -> _state.update { it.withToggled(intent.startsAtEpochMs) }
            is BookSessionContract.Intent.OnModeSelected -> _state.update { it.copy(deliveryMode = intent.mode) }
            is BookSessionContract.Intent.OnNoteChanged ->
                _state.update { it.copy(note = intent.text.take(MAX_NOTE_LENGTH)) }
            BookSessionContract.Intent.OnBookClicked -> book()
            BookSessionContract.Intent.OnAlertClicked -> toggleAlert()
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

    private fun open(intent: BookSessionContract.Intent.Load) {
        if (loadedCoachId == intent.coachId) {
            refreshIfNothingFree(intent.coachId)
            return
        }
        loadedCoachId = intent.coachId
        pickedTime = intent.startsAtEpochMs
        load(intent.coachId)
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
                        deliveryMode = coach.deliveryMode.takeIf { mode -> mode != DeliveryMode.BOTH },
                        times = it.times.withFreeTimes(free)
                    ).withPickedTime()
                }
                loadLaterWeeks()
                loadAlert(coachId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load the free times") }
            }
        }
    }

    /** Whoever comes back to "No free times" may have just been told that there are some. */
    private fun refreshIfNothingFree(coachId: String) {
        val s = _state.value
        if (s.isLoading || s.coach == null || s.times.freeTimes.isNotEmpty()) return
        viewModelScope.launch {
            runCatching { bookingRepository.getFreeTimes(coachId) }.onSuccess { free ->
                _state.update { it.copy(times = it.times.withFreeTimes(free)) }
            }
            loadAlert(coachId)
        }
    }

    /** Without an answer it shows as off, and turning it on again does no harm. */
    private suspend fun loadAlert(coachId: String) {
        if (_state.value.times.freeTimes.isNotEmpty()) return
        runCatching { bookingRepository.isAlertOn(coachId) }
            .onSuccess { isOn -> _state.update { if (it.isSavingAlert) it else it.copy(isAlertOn = isOn) } }
    }

    private fun toggleAlert() {
        val s = _state.value
        val coach = s.coach
        if (coach == null || s.isSavingAlert) return
        _state.update { it.copy(isSavingAlert = true) }
        viewModelScope.launch {
            val isOn = bookingRepository.trySetAlert(coach, !s.isAlertOn)
            _state.update { it.copy(isSavingAlert = false, isAlertOn = isOn) }
        }
    }

    /** Only an offer, so a failure isn't shown. */
    private fun loadLaterWeeks() {
        laterWeeksJob?.cancel()
        val s = _state.value
        val coach = s.coach
        val time = s.times.selectedTime
        if (!s.isReviewing || coach == null || time == null) return
        // Those of the time that was picked before can't be booked with this one.
        if (time != laterWeeksOf) _state.update { it.copy(laterWeeks = emptyList(), pickedWeeks = emptySet()) }
        laterWeeksOf = time
        laterWeeksJob = viewModelScope.launch {
            runCatching { bookingRepository.getLaterWeeks(coach.id, time) }.onSuccess { weeks ->
                _state.update { it.copy(laterWeeks = weeks, pickedWeeks = it.pickedWeeks intersect weeks.toSet()) }
            }
        }
    }

    private fun BookSessionContract.State.withToggled(week: Long) = when {
        // What is being sent can't change any more.
        isBooking || week !in laterWeeks -> this
        week in pickedWeeks -> copy(pickedWeeks = pickedWeeks - week)
        else -> copy(pickedWeeks = pickedWeeks + week)
    }

    /** Goes on to the last step, unless someone else was faster. */
    private fun BookSessionContract.State.withPickedTime(): BookSessionContract.State {
        val time = pickedTime ?: return this
        val isFree = time in times.freeTimes
        return copy(
            times = times.copy(
                selectedDay = time.dateIn(times.timeZone).takeIf { it in times.days } ?: times.selectedDay,
                selectedTime = time.takeIf { isFree },
                takenTime = time.takeUnless { isFree }
            ),
            isReviewing = isFree
        )
    }

    private fun book() {
        val s = _state.value
        if (!s.canBook) return
        val coach = checkNotNull(s.coach)
        val time = checkNotNull(s.times.selectedTime)
        val mode = checkNotNull(s.deliveryMode)
        val note = s.note.trim()
        val later = s.pickedWeeks.sorted()
        val requestId = requestIds.idFor(listOf(time, later, mode, note))
        _state.update { it.copy(isBooking = true) }
        viewModelScope.launch {
            try {
                bookingRepository.book(CreateBookingRequestBody(coach.id, time, later, mode, note, requestId))
                requestIds.confirm(requestId)
                _effect.send(
                    BookSessionContract.Effect.ShowSnackbar(
                        bookedMessage(s, time, coach.name),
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
            _state.update { it.copy(isReviewing = false, times = it.times.withTaken(time)) }
            // Others may be gone as well. If this fails, the next attempt finds out.
            runCatching { bookingRepository.getFreeTimes(coachId) }.onSuccess { free ->
                _state.update { it.copy(times = it.times.withFreeTimes(free)) }
            }
            loadAlert(coachId)
            return
        }
        if (api?.isLaterTimeTaken == true) loadLaterWeeks()
        _effect.send(
            BookSessionContract.Effect.ShowSnackbar(
                message = when {
                    api?.isCoachNotAccepting == true -> "$coachName isn't accepting new coachees right now"
                    api?.isLaterTimeTaken == true -> "One of the later weeks is no longer free. Nothing was booked yet."
                    else -> cause.message ?: "Couldn't book the session"
                },
                type = CoachSnackbarType.Error
            )
        )
    }
}

private fun bookedMessage(state: BookSessionContract.State, time: Long, coachName: String): String {
    val start = time.startLabel(state.times.timeZone)
    val later = when (val count = state.pickedWeeks.size) {
        0 -> ""
        1 -> " and 1 later week"
        else -> " and $count later weeks"
    }
    return "Booked: $start$later with $coachName"
}
