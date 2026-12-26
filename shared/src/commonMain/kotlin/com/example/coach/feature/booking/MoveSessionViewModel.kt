package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.network.ApiException
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel for moving a session to another time, implementing MVI via [MoveSessionContract]. */
class MoveSessionViewModel(private val bookingRepository: BookingRepository) : ViewModel() {

    private val _state = MutableStateFlow(MoveSessionContract.State())
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the screen while the session
    // is being moved. The result then waits until the screen is shown again.
    private val _effect = Channel<MoveSessionContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var bookingId: String? = null

    fun handleIntent(intent: MoveSessionContract.Intent) {
        when (intent) {
            is MoveSessionContract.Intent.Load -> if (bookingId != intent.bookingId) {
                bookingId = intent.bookingId
                load(intent.bookingId)
            }
            MoveSessionContract.Intent.OnRetryClicked -> bookingId?.let(::load)
            is MoveSessionContract.Intent.OnDaySelected ->
                _state.update { if (it.isMoving) it else it.copy(times = it.times.withDay(intent.day)) }
            is MoveSessionContract.Intent.OnTimeSelected ->
                _state.update { if (it.isMoving) it else it.copy(times = it.times.withTime(intent.startsAtEpochMs)) }
            MoveSessionContract.Intent.OnMoveClicked -> move()
            // While moving, the answer decides where to go.
            MoveSessionContract.Intent.OnBackClicked -> if (!_state.value.isMoving) {
                viewModelScope.launch { _effect.send(MoveSessionContract.Effect.NavigateBack) }
            }
        }
    }

    private fun load(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val booking = bookingRepository.booking(id).first().getOrThrow()
                val free = bookingRepository.getTimesToMove(booking.id)
                val times = _state.value.times.withFreeTimes(free).startingNear(booking.startsAtEpochMs)
                _state.update { it.copy(isLoading = false, booking = booking, times = times) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load the free times") }
            }
        }
    }

    private fun move() {
        val s = _state.value
        if (!s.canMove) return
        val booking = checkNotNull(s.booking)
        val time = checkNotNull(s.times.selectedTime)
        _state.update { it.copy(isMoving = true) }
        viewModelScope.launch {
            try {
                bookingRepository.move(booking.id, time)
                finish("Moved to ${time.startLabel(s.times.timeZone)}", CoachSnackbarType.Success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isMoving = false) }
                onMoveFailed(e, booking, time)
            }
        }
    }

    private suspend fun finish(message: String, type: CoachSnackbarType) {
        _effect.send(MoveSessionContract.Effect.ShowSnackbar(message, type))
        _effect.send(MoveSessionContract.Effect.NavigateBack)
    }

    private suspend fun onMoveFailed(cause: Exception, booking: Booking, time: Long) {
        val api = cause as? ApiException
        when {
            api?.isTimeTaken == true -> {
                _state.update { it.copy(times = it.times.withTaken(time)) }
                // Others may be gone as well. If this fails, the next attempt finds out.
                runCatching { bookingRepository.getTimesToMove(booking.id) }.onSuccess { free ->
                    _state.update { it.copy(times = it.times.withFreeTimes(free)) }
                }
            }
            api?.isSessionChanged == true -> {
                bookingRepository.refresh()
                finish("This session can't be moved any more", CoachSnackbarType.Error)
            }
            else -> _effect.send(
                MoveSessionContract.Effect.ShowSnackbar(
                    cause.message ?: "Couldn't move the session",
                    CoachSnackbarType.Error
                )
            )
        }
    }
}
