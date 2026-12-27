package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.FreeTimes
import com.example.coach.core.network.ApiException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

/** ViewModel for suggesting a time, implementing MVI via [SuggestTimeContract]. */
class SuggestTimeViewModel(
    private val bookingRepository: BookingRepository,
    private val queriesRepository: QueriesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SuggestTimeContract.State())
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the screen while the
    // suggestion is being sent. The result then waits until it is shown again.
    private val _effect = Channel<SuggestTimeContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val requestIds = RequestIds()
    private var loaded: SuggestTimeContract.Intent.Load? = null
    private var loading: Job? = null

    fun handleIntent(intent: SuggestTimeContract.Intent) {
        when (intent) {
            // Again each time the screen is shown: the hours may have been changed from here.
            is SuggestTimeContract.Intent.Load -> {
                loaded = intent
                load(intent.coachId)
            }
            SuggestTimeContract.Intent.OnRetryClicked -> loaded?.let { load(it.coachId) }
            is SuggestTimeContract.Intent.OnDaySelected ->
                _state.update { if (it.isSending) it else it.copy(times = it.times.withDay(intent.day)) }
            is SuggestTimeContract.Intent.OnTimeSelected ->
                _state.update { if (it.isSending) it else it.copy(times = it.times.withTime(intent.startsAtEpochMs)) }
            SuggestTimeContract.Intent.OnOtherTimesClicked -> if (!_state.value.isSending) showOtherTimes()
            SuggestTimeContract.Intent.OnSendClicked -> send()
            SuggestTimeContract.Intent.OnHoursClicked -> emit(SuggestTimeContract.Effect.NavigateToHours)
            // While sending, the answer decides where to go.
            SuggestTimeContract.Intent.OnBackClicked ->
                if (!_state.value.isSending) emit(SuggestTimeContract.Effect.NavigateBack)
        }
    }

    private fun emit(effect: SuggestTimeContract.Effect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun load(coachId: String) {
        loading?.cancel()
        loading = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val free = getTimes(coachId)
                _state.update { it.copy(isLoading = false, times = it.times.withFreeTimes(free)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load your free times") }
            }
        }
    }

    private fun showOtherTimes() {
        val coachId = loaded?.coachId ?: return
        _state.update {
            val none = it.times.copy(freeTimes = emptyList(), selectedTime = null, takenTime = null)
            it.copy(isOutsideHours = !it.isOutsideHours, times = none)
        }
        load(coachId)
    }

    private suspend fun getTimes(coachId: String): FreeTimes {
        val free = bookingRepository.getFreeTimes(coachId)
        val minutes = free.sessionMinutes
        if (minutes == null || !_state.value.isOutsideHours) return free
        val hours = bookingRepository.getHours()
        val timeZone = _state.value.times.timeZone
        val times = timesToSuggest(
            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
            timeZone = timeZone,
            hoursTimeZone = hours.timeZone?.let(TimeZone::of) ?: timeZone,
            sessionMinutes = minutes,
            daysOff = hours.daysOff,
            sessions = bookingRepository.upcoming(asCoach = true).first().getOrThrow()
        )
        // The free ones are in the other list: anyone can book those.
        return FreeTimes(minutes, times - free.startsAtEpochMs.toSet())
    }

    private fun send() {
        val s = _state.value
        val chat = loaded ?: return
        val time = s.times.selectedTime?.takeIf { s.canSend } ?: return
        val requestId = requestIds.idFor(time)
        _state.update { it.copy(isSending = true) }
        viewModelScope.launch {
            try {
                queriesRepository.suggestTime(chat.threadId, time, requestId)
                requestIds.confirm(requestId)
                _effect.send(SuggestTimeContract.Effect.Sent)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSending = false) }
                onSendFailed(e, chat.coachId, time)
            }
        }
    }

    private suspend fun onSendFailed(cause: Exception, coachId: String, time: Long) {
        if ((cause as? ApiException)?.isTimeTaken == true) {
            _state.update { it.copy(times = it.times.withTaken(time)) }
            // Others may be gone as well. If this fails, the next attempt finds out.
            runCatching { getTimes(coachId) }.onSuccess { free ->
                _state.update { it.copy(times = it.times.withFreeTimes(free.copy(startsAtEpochMs = free.startsAtEpochMs - time))) }
            }
            return
        }
        _effect.send(
            SuggestTimeContract.Effect.ShowSnackbar(
                cause.message ?: "Couldn't send the suggestion",
                CoachSnackbarType.Error
            )
        )
    }
}
