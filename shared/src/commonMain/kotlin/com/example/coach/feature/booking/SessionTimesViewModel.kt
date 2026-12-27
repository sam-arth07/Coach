package com.example.coach.feature.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.UserRepository
import com.example.coach.core.link.coachPageUrl
import com.example.coach.core.model.ListingStatus
import com.example.coach.core.model.OwnTime
import com.example.coach.core.network.ApiException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Clock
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
import kotlinx.datetime.TimeZone

/** ViewModel for closing single times, implementing MVI via [SessionTimesContract]. */
class SessionTimesViewModel(
    private val bookingRepository: BookingRepository,
    private val session: SessionManager,
    private val userRepository: UserRepository,
    private val profileRepository: CoachProfileRepository
) : ViewModel() {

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
            SessionTimesContract.Intent.OnShareClicked -> share()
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

    private fun share() {
        if (_state.value.isPreparingShare) return
        _state.update { it.copy(isPreparingShare = true) }
        viewModelScope.launch {
            try {
                // Some may have been booked since the screen was opened.
                requests.withLock {
                    val own = bookingRepository.getOwnTimes()
                    _state.update { it.copy(times = own.times) }
                }
                val now = Clock.System.now().toEpochMilliseconds()
                val times = _state.value.openTimes.filter { it > now }
                if (times.isEmpty()) {
                    CoachSnackbarManager.show("You have no free times left to share", CoachSnackbarType.Info)
                } else {
                    val text = freeTimesText(times, bookablePageUrl(), _state.value.timeZone)
                    _effect.emit(SessionTimesContract.Effect.ShareText(text))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CoachSnackbarManager.show(e.message ?: "Couldn't share your times", CoachSnackbarType.Error)
            } finally {
                _state.update { it.copy(isPreparingShare = false) }
            }
        }
    }

    /** Null while nobody can book there, because the coach is paused or the profile lacks something. */
    private suspend fun bookablePageUrl(): String? {
        profileRepository.ensureLoaded()
        if (profileRepository.profile.value.listingStatus != ListingStatus.LISTED) return null
        return coachPageUrl(userRepository.getId())
    }

    /** Shows at once, and is taken back if saving it fails. */
    private fun toggle(time: OwnTime) {
        val startsAt = time.startsAtEpochMs
        val closed = !time.closed
        val coachId = session.account?.userId
        _state.update { it.copy(pending = it.pending + (startsAt to closed)) }
        viewModelScope.launch {
            // Leaving the screen must not drop what was tapped last.
            withContext(NonCancellable) {
                requests.withLock {
                    // By its turn, someone else may be signed in, whose times these aren't.
                    if (session.account?.userId == coachId) save(startsAt, closed)
                    // Unless it was tapped again meanwhile, which has its own request.
                    _state.update {
                        if (it.pending[startsAt] == closed) it.copy(pending = it.pending - startsAt) else it
                    }
                }
            }
        }
    }

    private suspend fun save(startsAt: Long, closed: Boolean) {
        try {
            val own = bookingRepository.setTimeClosed(startsAt, closed)
            _state.update { it.copy(times = own.times) }
        } catch (e: Exception) {
            // Not an effect: the coach may have left, and must still hear that learners can book it.
            CoachSnackbarManager.show(notSavedMessage(e, startsAt, _state.value.timeZone), CoachSnackbarType.Error)
            if (e.isTimeTaken) {
                // If this fails as well, the time stays on screen until the next visit.
                runCatching { bookingRepository.getOwnTimes() }
                    .onSuccess { own -> _state.update { it.copy(times = own.times) } }
            }
        }
    }
}

private val Exception.isTimeTaken get() = (this as? ApiException)?.isTimeTaken == true

/** Names the time, because the coach may be on another screen by now. */
internal fun notSavedMessage(cause: Exception, startsAtEpochMs: Long, timeZone: TimeZone): String {
    val time = startsAtEpochMs.startLabel(timeZone)
    return if (cause.isTimeTaken) "$time was just booked or has passed" else "Couldn't save $time. Try again."
}
