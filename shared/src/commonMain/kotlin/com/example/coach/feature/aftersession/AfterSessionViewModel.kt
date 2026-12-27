package com.example.coach.feature.aftersession

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.AccountCache
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.data.load
import com.example.coach.core.data.save
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Later than this, few remember enough of a session to write or rate anything. */
private val askedFor = 2.days

/** When the latest session that someone doesn't want to be asked about ended, for each role. */
private fun dismissedKey(isCoachView: Boolean) = if (isCoachView) "after_session_coach" else "after_session_coachee"

/** ViewModel for what is left to do after a session, implementing MVI via [AfterSessionContract]. */
class AfterSessionViewModel(
    private val bookingRepository: BookingRepository,
    private val reviewRepository: ReviewRepository,
    private val session: SessionManager,
    private val cache: AccountCache
) : ViewModel() {

    private val _state = MutableStateFlow(AfterSessionContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<AfterSessionContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    fun handleIntent(intent: AfterSessionContract.Intent) {
        if (intent == AfterSessionContract.Intent.OnShown) return load()
        val asked = _state.value.session ?: return
        when (intent) {
            AfterSessionContract.Intent.OnShown -> Unit
            AfterSessionContract.Intent.OnSessionClicked -> emit(AfterSessionContract.Effect.NavigateToSession(asked.id))
            AfterSessionContract.Intent.OnSummaryClicked -> emit(AfterSessionContract.Effect.NavigateToSummary(asked.id))
            AfterSessionContract.Intent.OnPaidClicked -> notePaid(asked)
            is AfterSessionContract.Intent.OnRated ->
                emit(AfterSessionContract.Effect.NavigateToRating(asked.threadId, intent.rating))
            AfterSessionContract.Intent.OnDismissed -> {
                loadJob?.cancel()
                cache.save(dismissedKey(_state.value.isCoachView), asked.endsAtEpochMs)
                _state.update { it.copy(session = null) }
            }
        }
    }

    private fun load() {
        // The answer could be from before the payment was noted.
        if (_state.value.isSavingPaid) return
        loadJob?.cancel()
        val role = session.activeRole
        if (role != UserRole.COACH && role != UserRole.COACHEE) {
            _state.value = AfterSessionContract.State()
            return
        }
        loadJob = viewModelScope.launch {
            val isCoachView = role == UserRole.COACH
            // Nothing depends on it, so a failure isn't shown. What was asked before stays.
            val found = runCatching {
                val recent = bookingRepository.getPast(isCoachView, offset = 0).items.recent(isCoachView)
                if (isCoachView) recent.firstOrNull { it.summary.isEmpty() } else recent.firstOrNull()?.takeIf { isUnrated(it) }
            }
            found.onSuccess { booking -> _state.update { it.copy(session = booking, isCoachView = isCoachView) } }
        }
    }

    /** Those that took place a short while ago and weren't dismissed, latest first. */
    private fun List<Booking>.recent(isCoachView: Boolean): List<Booking> {
        val since = maxOf(
            (Clock.System.now() - askedFor).toEpochMilliseconds(),
            cache.load<Long>(dismissedKey(isCoachView)) ?: 0
        )
        return filter { it.status == BookingStatus.CONFIRMED && !it.accountDeleted && it.endsAtEpochMs > since }
            .sortedByDescending { it.endsAtEpochMs }
    }

    private suspend fun isUnrated(booking: Booking) = reviewRepository.getMyReview(booking.coachId) == null

    private fun notePaid(asked: Booking) {
        if (asked.paid || _state.value.isSavingPaid) return
        loadJob?.cancel()
        _state.update { it.copy(isSavingPaid = true) }
        viewModelScope.launch {
            try {
                val paid = bookingRepository.setPaid(asked.id, paid = true)
                _state.update { s -> s.copy(session = s.session?.let { if (it.id == paid.id) paid else it }) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Not an effect: the coach may be writing the summary by now, and must still hear it.
                CoachSnackbarManager.show(e.message ?: "Couldn't note the payment", CoachSnackbarType.Error)
            } finally {
                _state.update { it.copy(isSavingPaid = false) }
            }
        }
    }

    private fun emit(effect: AfterSessionContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }
}
