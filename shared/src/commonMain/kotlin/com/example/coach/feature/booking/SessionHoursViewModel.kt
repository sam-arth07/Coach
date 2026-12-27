package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.model.BookingHours
import com.example.coach.core.model.HoursWindow
import com.example.coach.core.model.MINUTES_PER_DAY
import com.example.coach.core.model.meetingLinkIn
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone

/** ViewModel for a coach's session hours, implementing MVI via [SessionHoursContract]. */
class SessionHoursViewModel(
    private val bookingRepository: BookingRepository,
    private val profileRepository: CoachProfileRepository
) : ViewModel() {

    private val phoneTimeZone = TimeZone.currentSystemDefault().id

    private val _state = MutableStateFlow(SessionHoursContract.State(phoneTimeZone = phoneTimeZone))
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SessionHoursContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        load()
    }

    fun handleIntent(intent: SessionHoursContract.Intent) {
        when (intent) {
            SessionHoursContract.Intent.OnRetryClicked -> load()
            is SessionHoursContract.Intent.Edit -> {
                edit { it.after(intent) }
                closePicker()
            }
            is SessionHoursContract.Intent.OnTimeClicked -> _state.update { it.copy(picking = intent.picking) }
            is SessionHoursContract.Intent.OnTimePicked -> pick(intent.minute)
            SessionHoursContract.Intent.OnAddDayOffClicked -> _state.update { it.copy(isPickingDayOff = true) }
            SessionHoursContract.Intent.OnPickerDismissed -> closePicker()
            SessionHoursContract.Intent.OnUsePhoneTimeZoneClicked -> edit { it.copy(timeZone = phoneTimeZone) }
            SessionHoursContract.Intent.OnSaveClicked -> save()
            SessionHoursContract.Intent.OnCloseTimeClicked -> emit(SessionHoursContract.Effect.NavigateToSessionTimes)
            SessionHoursContract.Intent.OnBackClicked -> goBack()
            SessionHoursContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                emit(SessionHoursContract.Effect.NavigateBack)
            }
            SessionHoursContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun emit(effect: SessionHoursContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    /** A change made during a save would be lost when the screen closes after it. */
    private fun edit(change: (BookingHours) -> BookingHours) =
        _state.update { if (it.isSaving) it else it.copy(hours = change(it.hours)) }

    private fun BookingHours.after(change: SessionHoursContract.Intent.Edit): BookingHours = when (change) {
        is SessionHoursContract.Intent.OnLengthSelected -> copy(sessionMinutes = change.minutes)
        is SessionHoursContract.Intent.OnDayAdded -> withDay(change.day)
        is SessionHoursContract.Intent.OnMoreHoursClicked -> copy(windows = windows + listOfNotNull(nextWindow(change.day)))
        is SessionHoursContract.Intent.OnWindowRemoved -> copy(windows = windows.filterIndexed { i, _ -> i != change.index })
        is SessionHoursContract.Intent.OnDayOffPicked -> copy(daysOff = (daysOff + change.date).distinct().sorted())
        is SessionHoursContract.Intent.OnDayOffRemoved -> copy(daysOff = daysOff - change.date)
        is SessionHoursContract.Intent.OnMeetingLinkChanged -> copy(meetingLink = change.text)
        is SessionHoursContract.Intent.OnAddressChanged -> copy(address = change.text)
    }

    private fun goBack() {
        // The hours may already have reached the backend, so there is nothing to discard any more.
        if (_state.value.isSaving) return
        if (_state.value.hasUnsavedChanges) {
            _state.update { it.copy(isConfirmingDiscard = true) }
        } else {
            emit(SessionHoursContract.Effect.NavigateBack)
        }
    }

    /** Most coaches have the same hours on every day, so a new day starts with those of the last one added. */
    private fun BookingHours.withDay(day: DayOfWeek): BookingHours {
        val lastDay = windows.lastOrNull()?.day
        val copied = windows.filter { it.day == lastDay }.map { it.copy(day = day) }
        return copy(windows = windows + copied.ifEmpty { listOfNotNull(nextWindow(day)) })
    }

    private fun pick(minute: Int) {
        val picking = _state.value.picking ?: return
        edit { hours ->
            hours.copy(
                windows = hours.windows.mapIndexed { i, window ->
                    when {
                        i != picking.index -> window
                        picking.isStart -> window.startingAt(minute)
                        else -> window.copy(endMinute = minute)
                    }
                }
            )
        }
        closePicker()
    }

    private fun closePicker() = _state.update { it.copy(picking = null, isPickingDayOff = false) }

    /** Moves the whole window, as far as the day allows. */
    private fun HoursWindow.startingAt(minute: Int) =
        copy(startMinute = minute, endMinute = minOf(minute + endMinute - startMinute, MINUTES_PER_DAY))

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val loaded = bookingRepository.getHours()
                val hours = loaded.copy(
                    timeZone = loaded.timeZone ?: phoneTimeZone,
                    sessionMinutes = loaded.sessionMinutes ?: 60
                )
                _state.update { it.copy(isLoading = false, hours = hours, saved = hours) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load your hours") }
            }
        }
    }

    private fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                // Without an answer there is nothing to compare with, so nothing to celebrate.
                val wasBookable = runCatching {
                    profileRepository.ensureLoaded()
                    profileRepository.profile.value.isBookable
                }.getOrDefault(true)
                bookingRepository.saveHours(s.hours.copy(meetingLink = s.hours.meetingLink?.let(::meetingLinkIn)))
                // The days on the profile follow from the hours. If this fails they
                // are only out of date on this phone, until the next launch.
                runCatching { profileRepository.reload() }
                _state.update { it.copy(saved = s.hours) }
                if (!wasBookable && profileRepository.profile.value.isBookable) {
                    _effect.emit(SessionHoursContract.Effect.NavigateToReady)
                    return@launch
                }
                val message = if (s.hours.windows.isEmpty()) "Saved. Nobody can book you now" else "Hours saved"
                _effect.emit(SessionHoursContract.Effect.ShowSnackbar(message, CoachSnackbarType.Success))
                _effect.emit(SessionHoursContract.Effect.NavigateBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    SessionHoursContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't save your hours",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }
}
