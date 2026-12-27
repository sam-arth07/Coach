package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.model.Booking
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.time.dateLabel
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

/** ViewModel for the list of sessions, implementing MVI via [SessionsContract]. */
class SessionsViewModel(
    private val bookingRepository: BookingRepository,
    session: SessionManager
) : ViewModel() {

    private val isCoachView = session.activeRole == UserRole.COACH

    private val _state = MutableStateFlow(SessionsContract.State(isCoachView = isCoachView))
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SessionsContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var pastJob: Job? = null
    private var zoneJob: Job? = null

    init {
        val saved = bookingRepository.savedUpcoming(isCoachView)
        if (saved.isNotEmpty()) _state.update { it.copy(upcoming = saved) }
        viewModelScope.launch {
            bookingRepository.upcoming(isCoachView).collect { result ->
                result.onSuccess(::showUpcoming).onFailure(::showFailure)
            }
        }
        loadPast()
        viewModelScope.launch { bookingRepository.edits.collect(::showEdited) }
        viewModelScope.launch { bookingRepository.loaded.collect(::showNewest) }
    }

    fun handleIntent(intent: SessionsContract.Intent) {
        when (intent) {
            SessionsContract.Intent.OnShown -> loadTimeZone()
            SessionsContract.Intent.OnRetryClicked -> {
                _state.update { it.copy(error = null) }
                bookingRepository.refresh()
                loadPast()
            }
            is SessionsContract.Intent.OnSessionClicked ->
                emit(SessionsContract.Effect.NavigateToSession(intent.bookingId))
            SessionsContract.Intent.OnShowMoreClicked -> if (pastJob?.isActive != true) loadMorePast()
            is SessionsContract.Intent.OnUnpaidOnlyChanged -> loadPast(intent.isUnpaidOnly)
            SessionsContract.Intent.OnGetStartedClicked -> emit(
                if (isCoachView) SessionsContract.Effect.NavigateToSessionHours else SessionsContract.Effect.NavigateToHome
            )
            SessionsContract.Intent.OnCloseTimeClicked -> emit(SessionsContract.Effect.NavigateToSessionTimes)
            SessionsContract.Intent.OnLearnersClicked -> emit(SessionsContract.Effect.NavigateToLearners)
            SessionsContract.Intent.OnHoursClicked -> emit(SessionsContract.Effect.NavigateToSessionHours)
            is SessionsContract.Intent.DayOffIntent -> handleDayOffIntent(intent)
            SessionsContract.Intent.OnBackClicked -> emit(SessionsContract.Effect.NavigateBack)
        }
    }

    private fun handleDayOffIntent(intent: SessionsContract.Intent.DayOffIntent) {
        when (intent) {
            is SessionsContract.Intent.OnTakeDayOffClicked -> _state.update { it.copy(dayOff = it.dayOffWith(intent.startsAtEpochMs)) }
            is SessionsContract.Intent.OnDayOffReasonChanged ->
                _state.update { it.copy(dayOffReason = intent.text.take(MAX_REASON_LENGTH)) }
            SessionsContract.Intent.OnDayOffConfirmed -> takeDayOff()
            SessionsContract.Intent.OnDayOffDismissed ->
                _state.update { if (it.dayOff?.isSaving == true) it else it.copy(dayOff = null) }
        }
    }

    private fun takeDayOff() {
        val dayOff = _state.value.dayOff?.takeIf { !it.isSaving } ?: return
        _state.update { it.copy(dayOff = dayOff.copy(isSaving = true)) }
        viewModelScope.launch {
            try {
                val cancelled = bookingRepository.takeDayOff(dayOff.day, _state.value.dayOffReason.trim())
                _state.update { it.copy(dayOffReason = "") }
                val text = "${dayOff.day.dateLabel()} is off, and ${sessionCount(cancelled)} cancelled"
                _effect.emit(SessionsContract.Effect.ShowSnackbar(text, CoachSnackbarType.Success))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Some of it may have worked. The reason stays for another try.
                bookingRepository.refresh()
                val text = e.message ?: "Couldn't take the day off"
                _effect.emit(SessionsContract.Effect.ShowSnackbar(text, CoachSnackbarType.Error))
            } finally {
                _state.update { it.copy(dayOff = null) }
            }
        }
    }

    private fun emit(effect: SessionsContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun showUpcoming(sessions: List<Booking>) {
        val ids = sessions.map { it.id }.toSet()
        val hasOneLeft = _state.value.upcoming.orEmpty().any { it.id !in ids }
        _state.update { it.copy(upcoming = sessions, isOutOfDate = false, error = if (it.past == null) it.error else null) }
        // It ended or was cancelled, so it belongs to the past ones now. Or those couldn't be loaded before.
        val isPastMissing = _state.value.past == null && pastJob?.isActive != true
        if (hasOneLeft || isPastMissing) loadPast()
    }

    private fun showFailure(cause: Throwable) {
        _state.update {
            // The next sessions matter most, so they stay.
            if (it.upcoming.isNullOrEmpty()) {
                it.copy(error = cause.message ?: "Couldn't load your sessions")
            } else {
                it.copy(isOutOfDate = true)
            }
        }
    }

    /** The other side may have changed it since the list was loaded. */
    private fun showNewest(session: Booking) = _state.update { s ->
        s.copy(past = s.past?.map { if (it.id == session.id) session else it })
    }

    private fun showEdited(changed: Booking) {
        val isListed = _state.value.past.orEmpty().any { it.id == changed.id }
        // One that isn't paid after all belongs into the list of those again.
        if (_state.value.isUnpaidOnly && !changed.paid && !isListed) return loadPast()
        _state.update { s ->
            val past = s.past.orEmpty()
            when {
                !isListed -> s
                s.isUnpaidOnly && changed.paid -> s.copy(past = past.filter { it.id != changed.id }, pastTotal = s.pastTotal - 1)
                else -> s.copy(past = past.map { if (it.id == changed.id) changed else it })
            }
        }
        // The loaded ones are all paid, but there are more.
        if (_state.value.past.orEmpty().isEmpty() && _state.value.hasMorePast) loadPast() else loadEarnings()
    }

    /** The list works without it, so a failure isn't shown. */
    private fun loadEarnings() {
        if (!isCoachView) return
        viewModelScope.launch {
            runCatching { bookingRepository.getEarnings() }
                .onSuccess { earnings -> _state.update { it.copy(earnings = earnings) } }
        }
    }

    /** A day off in an old zone could be another day, so there is none to take if this fails. */
    private fun loadTimeZone() {
        if (!isCoachView) return
        zoneJob?.cancel()
        zoneJob = viewModelScope.launch {
            val zone = runCatching { bookingRepository.getHours().timeZone?.let(TimeZone::of) }.getOrNull()
            // A newer request replaced this one.
            ensureActive()
            _state.update { it.copy(hoursTimeZone = zone) }
        }
    }

    private suspend fun getPast(isUnpaidOnly: Boolean, offset: Int) =
        if (isUnpaidOnly) bookingRepository.getUnpaid(offset) else bookingRepository.getPast(isCoachView, offset)

    private fun loadPast(isUnpaidOnly: Boolean = _state.value.isUnpaidOnly) {
        loadEarnings()
        if (_state.value.hoursTimeZone == null && zoneJob?.isActive != true) loadTimeZone()
        pastJob?.cancel()
        _state.update { it.copy(isLoadingMore = false) }
        pastJob = viewModelScope.launch {
            try {
                val page = getPast(isUnpaidOnly, offset = 0)
                _state.update {
                    it.copy(
                        past = page.items,
                        pastTotal = page.total,
                        isUnpaidOnly = isUnpaidOnly,
                        error = if (it.upcoming == null) it.error else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ones that did load stay on screen.
                if (_state.value.past == null) {
                    showFailure(e)
                } else if (isUnpaidOnly != _state.value.isUnpaidOnly) {
                    showCouldNotLoad(e)
                }
            }
        }
    }

    private fun loadMorePast() {
        _state.update { it.copy(isLoadingMore = true) }
        pastJob = viewModelScope.launch {
            try {
                val page = getPast(_state.value.isUnpaidOnly, offset = _state.value.past.orEmpty().size)
                _state.update {
                    it.copy(past = (it.past.orEmpty() + page.items).distinctBy(Booking::id), pastTotal = page.total)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showCouldNotLoad(e)
            }
            _state.update { it.copy(isLoadingMore = false) }
        }
    }

    private fun showCouldNotLoad(cause: Throwable) =
        emit(SessionsContract.Effect.ShowSnackbar(cause.message ?: "Couldn't load your sessions", CoachSnackbarType.Error))
}
