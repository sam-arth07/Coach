package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.model.Inbox
import com.example.coach.core.network.ApiException
import com.example.coach.core.network.CreateBookingRequestBody
import com.example.coach.core.time.dateIn
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_NOTE_LENGTH = 500

/** ViewModel for booking a session, implementing MVI via [BookSessionContract]. */
class BookSessionViewModel(
    private val coachRepository: CoachRepository,
    private val bookingRepository: BookingRepository,
    private val queriesRepository: QueriesRepository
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

    init {
        viewModelScope.launch {
            queriesRepository.inbox(asCoach = false).collect { showThread() }
        }
    }

    fun handleIntent(intent: BookSessionContract.Intent) {
        when (intent) {
            is BookSessionContract.Intent.Load -> open(intent)
            BookSessionContract.Intent.OnRetryClicked -> loadedCoachId?.let(::load)
            is BookSessionContract.Intent.Edit -> _state.update { it.after(intent) }
            BookSessionContract.Intent.OnContinueClicked -> {
                _state.update { it.copy(isReviewing = it.times.selectedTime != null) }
                loadLaterWeeks()
            }
            BookSessionContract.Intent.OnBookClicked -> book()
            BookSessionContract.Intent.OnCalendarAppMissing -> emit(
                BookSessionContract.Effect.ShowSnackbar("There is no calendar app on this phone", CoachSnackbarType.Error)
            )
            BookSessionContract.Intent.OnAlertClicked -> toggleAlert()
            BookSessionContract.Intent.OnAskForTimeClicked -> askForTime()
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
            // They may have paid the coach in the meantime.
            viewModelScope.launch { loadPrepaid(intent.coachId) }
            return
        }
        loadedCoachId = intent.coachId
        pickedTime = intent.startsAtEpochMs
        showThread()
        load(intent.coachId)
    }

    private fun showThread() {
        val inbox = queriesRepository.inbox(asCoach = false).value as? Inbox.Loaded
        val thread = inbox?.threads?.firstOrNull { it.coachId == loadedCoachId }
        _state.update { it.copy(threadId = thread?.id) }
    }

    private fun askForTime() {
        val s = _state.value
        val coach = s.coach?.takeIf { s.canAskForTime } ?: return
        val draft = coach.askForTime(hasFreeTimes = s.times.freeTimes.isNotEmpty())
        emit(BookSessionContract.Effect.NavigateToMessage(coach.id, s.threadId, draft))
    }

    private fun goBack() {
        val s = _state.value
        when {
            // The session may be booked already, so the answer decides where to go.
            s.isBooking -> Unit
            // Back must not return to the form of a session that is booked.
            s.booked != null -> emit(BookSessionContract.Effect.NavigateToSessions)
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
                val free = getTimes(coachId)
                _state.update {
                    it.copy(
                        isLoading = false,
                        coach = coach,
                        deliveryMode = coach.deliveryMode.takeIf { mode -> mode != DeliveryMode.BOTH },
                        times = it.times.withFreeTimes(free)
                    ).withPickedTime()
                }
                loadLaterWeeks()
                loadPrepaid(coachId)
                loadAlert(coachId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load the free times") }
            }
        }
    }

    /** Without an answer the form shows the price. The backend counts them either way. */
    private suspend fun loadPrepaid(coachId: String) {
        runCatching { bookingRepository.getPrepaidSessions() }
            .onSuccess { prepaid ->
                // Booking uses them up, and the form still shows what it was booked with.
                _state.update { if (it.isBooking || it.booked != null) it else it.copy(prepaid = prepaid[coachId] ?: 0) }
            }
    }

    /** With the times that the coach suggested only to this learner. */
    private suspend fun getTimes(coachId: String): FreeTimes {
        val free = bookingRepository.getFreeTimes(coachId)
        val suggested = bookingRepository.getSuggestedTimes(coachId).startsAtEpochMs
        return free.copy(startsAtEpochMs = (free.startsAtEpochMs + suggested).distinct().sorted())
    }

    /** Whoever comes back to "No free times" may have just been told that there are some. */
    private fun refreshIfNothingFree(coachId: String) {
        val s = _state.value
        if (s.isLoading || s.coach == null || s.times.freeTimes.isNotEmpty()) return
        viewModelScope.launch {
            runCatching { getTimes(coachId) }.onSuccess { free ->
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

    private fun BookSessionContract.State.after(edit: BookSessionContract.Intent.Edit) = when (edit) {
        is BookSessionContract.Intent.OnDaySelected -> copy(times = times.withDay(edit.day))
        is BookSessionContract.Intent.OnTimeSelected -> copy(times = times.withTime(edit.startsAtEpochMs))
        is BookSessionContract.Intent.OnWeekToggled -> withToggled(edit.startsAtEpochMs)
        is BookSessionContract.Intent.OnModeSelected -> copy(deliveryMode = edit.mode)
        is BookSessionContract.Intent.OnNoteChanged -> copy(note = edit.text.take(MAX_NOTE_LENGTH))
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
                val booked = bookingRepository.book(CreateBookingRequestBody(coach.id, time, later, mode, note, requestId))
                requestIds.confirm(requestId)
                _state.update { it.copy(isBooking = false, booked = booked) }
                if (booked.prepaid && later.isNotEmpty()) countPrepaid(coach.id, later + time)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isBooking = false) }
                onBookingFailed(e, coach.id, coach.name, time)
            }
        }
    }

    /** What the form counted with may have changed before they were booked. */
    private suspend fun countPrepaid(coachId: String, times: List<Long>) {
        val upcoming = bookingRepository.upcoming(asCoach = false).first().getOrNull() ?: return
        val count = upcoming.count { it.coachId == coachId && it.startsAtEpochMs in times && it.prepaid }
        _state.update { it.copy(bookedPrepaid = count) }
    }

    private suspend fun onBookingFailed(cause: Exception, coachId: String, coachName: String, time: Long) {
        val api = cause as? ApiException
        if (api?.isTimeTaken == true) {
            _state.update { it.copy(isReviewing = false, times = it.times.withTaken(time)) }
            // Others may be gone as well. If this fails, the next attempt finds out.
            runCatching { getTimes(coachId) }.onSuccess { free ->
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
