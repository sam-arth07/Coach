package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_SUMMARY_LENGTH = 2000

/** ViewModel for the summary of a session, implementing MVI via [SessionSummaryContract]. */
class SessionSummaryViewModel(private val bookingRepository: BookingRepository) : ViewModel() {

    private val _state = MutableStateFlow(SessionSummaryContract.State())
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the screen while the summary is
    // being saved. The result then waits until the screen is shown again.
    private val _effect = Channel<SessionSummaryContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var bookingId: String? = null

    fun handleIntent(intent: SessionSummaryContract.Intent) {
        when (intent) {
            is SessionSummaryContract.Intent.Load -> if (bookingId != intent.bookingId) {
                bookingId = intent.bookingId
                load(intent.bookingId)
            }
            SessionSummaryContract.Intent.OnRetryClicked -> bookingId?.let(::load)
            // A change made during a save would be lost when the screen closes after it.
            is SessionSummaryContract.Intent.OnSummaryChanged ->
                _state.update { if (it.isSaving) it else it.copy(summary = intent.text.take(MAX_SUMMARY_LENGTH)) }
            SessionSummaryContract.Intent.OnSaveClicked -> save { SessionSummaryContract.Effect.NavigateBack }
            SessionSummaryContract.Intent.OnSaveAndPractiseClicked ->
                save { SessionSummaryContract.Effect.NavigateToPractice(it.threadId) }
            SessionSummaryContract.Intent.OnBackClicked -> goBack()
            SessionSummaryContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                leave()
            }
            SessionSummaryContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun leave() {
        viewModelScope.launch { _effect.send(SessionSummaryContract.Effect.NavigateBack) }
    }

    private fun goBack() {
        val s = _state.value
        when {
            // The summary may be saved already, so the answer decides where to go.
            s.isSaving -> Unit
            s.hasUnsavedChanges -> _state.update { it.copy(isConfirmingDiscard = true) }
            else -> leave()
        }
    }

    private fun load(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val booking = bookingRepository.booking(id).first().getOrThrow()
                _state.update { it.copy(isLoading = false, booking = booking, summary = booking.summary) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load this session") }
            }
        }
    }

    private fun save(next: (Booking) -> SessionSummaryContract.Effect) {
        val s = _state.value
        val id = bookingId
        if (id == null || !s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val booking = bookingRepository.setSummary(id, s.summary.trim())
                _state.update { it.copy(booking = booking, summary = booking.summary) }
                _effect.send(SessionSummaryContract.Effect.ShowSnackbar(savedMessage(booking), CoachSnackbarType.Success))
                _effect.send(next(booking))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _effect.send(
                    SessionSummaryContract.Effect.ShowSnackbar(e.message ?: "Couldn't save the summary", CoachSnackbarType.Error)
                )
            }
        }
    }

    private fun savedMessage(booking: Booking): String {
        val name = booking.coacheeName.substringBefore(' ').ifBlank { "Your coachee" }
        return if (booking.summary.isEmpty()) "Summary removed" else "Saved. $name can read it now"
    }
}
