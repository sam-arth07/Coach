package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Coach Home Screen implementing MVI.
 */
class CoachHomeViewModel(
    private val profileRepository: CoachProfileRepository,
    private val queriesRepository: QueriesRepository,
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CoachHomeContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var profileJob: Job? = null
    private var availabilityJob: Job? = null

    /** The last one that came from the repository, saved or loaded. */
    private var received = profileRepository.savedProfile()

    /** Where the coach put the switch, until that is saved. */
    private var wantedAvailability: Boolean? = null

    init {
        showProfile()
        loadProfile()
        viewModelScope.launch {
            queriesRepository.coachStats().collect { stats -> _state.update { it.copy(stats = stats) } }
        }
        val saved = bookingRepository.savedUpcoming(asCoach = true)
        if (saved.isNotEmpty()) _state.update { it.copy(sessions = saved) }
        viewModelScope.launch {
            bookingRepository.upcoming(asCoach = true).collect { result ->
                result
                    .onSuccess { sessions -> _state.update { it.copy(sessions = sessions, sessionsFailed = false) } }
                    .onFailure { _state.update { it.copy(sessionsFailed = true) } }
            }
        }
        // Nothing depends on it, so a failure isn't shown.
        viewModelScope.launch {
            bookingRepository.progress(asCoach = true).collect { result ->
                result.onSuccess { progress -> _state.update { it.copy(progress = progress.takeIf { it.sessions > 0 }) } }
            }
        }
        viewModelScope.launch {
            queriesRepository.inbox(asCoach = true).collect { inbox ->
                val unread = (inbox as? Inbox.Loaded)?.threads.orEmpty().filter { it.unread }
                _state.update { it.copy(unreadThreads = unread) }
            }
        }
    }

    private fun loadProfile() {
        profileJob?.cancel()
        _state.update { it.copy(isLoading = it.profile == null, error = null) }
        profileJob = viewModelScope.launch {
            var hasFailed = false
            try {
                profileRepository.ensureLoaded()
            } catch (e: AccountDataException) {
                hasFailed = true
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
            // After a failure it is blank until another screen has loaded it.
            profileRepository.profile.dropWhile { hasFailed && it == CoachProfile() }.collect { profile ->
                received = profile
                _state.update { it.copy(isLoading = false, error = null) }
                showProfile()
            }
        }
    }

    private fun showProfile() = _state.update { state ->
        state.copy(profile = received?.let { it.copy(availabilitySet = wantedAvailability ?: it.availabilitySet) })
    }

    fun handleIntent(intent: CoachHomeContract.Intent) {
        when (intent) {
            CoachHomeContract.Intent.OnAvailabilityToggled -> toggleAvailability()
            // Once loaded the profile is live, so only a failed load needs another go.
            CoachHomeContract.Intent.Refresh -> if (_state.value.error != null) loadProfile()
            is CoachHomeContract.Intent.Open -> emit(intent.destination())
        }
    }

    private fun CoachHomeContract.Intent.Open.destination(): CoachHomeContract.Effect = when (this) {
        is CoachHomeContract.Intent.OnChecklistItemClicked ->
            if (section == ProfileSection.SESSION_DAYS) {
                CoachHomeContract.Effect.NavigateToSessionHours()
            } else {
                CoachHomeContract.Effect.NavigateToEditProfile(section)
            }
        CoachHomeContract.Intent.OnProfileClicked -> CoachHomeContract.Effect.NavigateToCoachProfile
        CoachHomeContract.Intent.OnChatsClicked -> CoachHomeContract.Effect.NavigateToChats
        is CoachHomeContract.Intent.OnChatClicked -> CoachHomeContract.Effect.NavigateToChat(threadId)
        CoachHomeContract.Intent.OnSessionHoursClicked -> CoachHomeContract.Effect.NavigateToSessionHours()
        CoachHomeContract.Intent.OnAddPlaceClicked -> CoachHomeContract.Effect.NavigateToSessionHours(atPlace = true)
        CoachHomeContract.Intent.OnFreeTimesClicked -> CoachHomeContract.Effect.NavigateToSessionTimes
        is CoachHomeContract.Intent.OnSessionClicked -> CoachHomeContract.Effect.NavigateToSession(bookingId)
        CoachHomeContract.Intent.OnLearnersClicked -> CoachHomeContract.Effect.NavigateToLearners
        CoachHomeContract.Intent.OnReviewsClicked -> CoachHomeContract.Effect.NavigateToReviews
        CoachHomeContract.Intent.OnGalleryClicked -> CoachHomeContract.Effect.NavigateToGallery
    }

    private fun emit(effect: CoachHomeContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    /** The switch moves at once, and goes back if it couldn't be saved. */
    private fun toggleAvailability() {
        val shown = _state.value.profile ?: return
        wantedAvailability = !shown.availabilitySet
        showProfile()
        if (availabilityJob?.isActive == true) return
        availabilityJob = viewModelScope.launch {
            val problem = try {
                profileRepository.ensureLoaded()
                saveAvailability()
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Couldn't update availability"
            }
            wantedAvailability = null
            showProfile()
            problem?.let(::showOnceSeen)
        }
    }

    /** Saving can take a while. Whoever left the screen meanwhile is told once they are back. */
    private fun showOnceSeen(problem: String) {
        viewModelScope.launch {
            _effect.subscriptionCount.first { it > 0 }
            _effect.emit(CoachHomeContract.Effect.ShowSnackbar(problem, CoachSnackbarType.Error))
        }
    }

    /** Again if the switch was moved meanwhile. */
    private suspend fun saveAvailability() {
        do {
            val profile = profileRepository.profile.value
            val wanted = wantedAvailability ?: return
            if (profile.availabilitySet != wanted) profileRepository.update(profile.copy(availabilitySet = wanted))
            received = profileRepository.profile.value
        } while (wantedAvailability != wanted)
    }
}
