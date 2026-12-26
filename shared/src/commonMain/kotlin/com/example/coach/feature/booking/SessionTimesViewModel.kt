package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.OwnTime
import com.example.coach.core.network.ApiException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** ViewModel for closing single times, implementing MVI via [SessionTimesContract]. */
class SessionTimesViewModel(private val bookingRepository: BookingRepository) : ViewModel() {

    private val _state = MutableStateFlow(SessionTimesContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SessionTimesContract.Effect>()
    val effect = _effect.asSharedFlow()

    /** One request at a time, so that the last answer is the newest. */
    private val requests = Mutex()

    fun handleIntent(intent: SessionTimesContract.Intent) {
        when (intent) {
            // Again each time the screen is shown: the hours may have been changed from here.
            SessionTimesContract.Intent.Load -> load()
            is SessionTimesContract.Intent.OnDaySelected -> _state.update { it.copy(pickedDay = intent.day) }
            is SessionTimesContract.Intent.OnTimeClicked -> toggle(intent.time)
            SessionTimesContract.Intent.OnHoursClicked -> emit(SessionTimesContract.Effect.NavigateToHours)
            SessionTimesContract.Intent.OnBackClicked -> emit(SessionTimesContract.Effect.NavigateBack)
        }
    }

    private fun emit(effect: SessionTimesContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                requests.withLock {
                    val own = bookingRepository.getOwnTimes()
                    _state.update { it.copy(times = own.times, isLoading = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load your times") }
            }
        }
    }

    /** Shows at once, and is taken back if saving it fails. */
    private fun toggle(time: OwnTime) {
        val startsAt = time.startsAtEpochMs
        val closed = !time.closed
        _state.update { it.copy(pending = it.pending + (startsAt to closed)) }
        viewModelScope.launch {
            // Leaving the screen must not drop what was tapped last.
            withContext(NonCancellable) {
                requests.withLock {
                    try {
                        val own = bookingRepository.setTimeClosed(startsAt, closed)
                        _state.update { it.copy(times = own.times) }
                    } catch (e: Exception) {
                        showFailure(e)
                    }
                    // Unless it was tapped again meanwhile, which has its own request.
                    _state.update {
                        if (it.pending[startsAt] == closed) it.copy(pending = it.pending - startsAt) else it
                    }
                }
            }
        }
    }

    private suspend fun showFailure(cause: Exception) {
        val isTaken = (cause as? ApiException)?.isTimeTaken == true
        if (isTaken) {
            // If this fails as well, the time stays on screen until the next visit.
            runCatching { bookingRepository.getOwnTimes() }.onSuccess { own -> _state.update { it.copy(times = own.times) } }
        }
        _effect.emit(
            SessionTimesContract.Effect.ShowSnackbar(
                if (isTaken) {
                    "That time was just booked or has passed"
                } else {
                    cause.message ?: "Couldn't save that time"
                },
                CoachSnackbarType.Error
            )
        )
    }
}
