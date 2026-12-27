package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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

    init {
        _state.update { it.copy(profile = profileRepository.savedProfile()) }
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
        viewModelScope.launch {
            _state.update { it.copy(isLoading = it.profile == null, error = null) }
            try {
                profileRepository.ensureLoaded()
            } catch (e: AccountDataException) {
                _state.update { it.copy(isLoading = false, error = e.message) }
                return@launch
            }
            profileRepository.profile.collect { profile ->
                _state.update { it.copy(profile = profile, isLoading = false) }
            }
        }
    }

    fun handleIntent(intent: CoachHomeContract.Intent) {
        when (intent) {
            is CoachHomeContract.Intent.OnChecklistItemClicked -> emit(
                if (intent.section == ProfileSection.SESSION_DAYS) {
                    CoachHomeContract.Effect.NavigateToSessionHours
                } else {
                    CoachHomeContract.Effect.NavigateToEditProfile(intent.section)
                }
            )
            CoachHomeContract.Intent.OnProfileClicked -> emit(CoachHomeContract.Effect.NavigateToCoachProfile)
            CoachHomeContract.Intent.OnAvailabilityToggled -> toggleAvailability()
            CoachHomeContract.Intent.OnChatsClicked -> emit(CoachHomeContract.Effect.NavigateToChats)
            is CoachHomeContract.Intent.OnChatClicked -> emit(CoachHomeContract.Effect.NavigateToChat(intent.threadId))
            CoachHomeContract.Intent.OnSessionHoursClicked -> emit(CoachHomeContract.Effect.NavigateToSessionHours)
            is CoachHomeContract.Intent.OnSessionClicked ->
                emit(CoachHomeContract.Effect.NavigateToSession(intent.bookingId))
            CoachHomeContract.Intent.OnLearnersClicked -> emit(CoachHomeContract.Effect.NavigateToLearners)
            CoachHomeContract.Intent.OnReviewsClicked -> emit(CoachHomeContract.Effect.NavigateToReviews)
            CoachHomeContract.Intent.OnGalleryClicked -> emit(CoachHomeContract.Effect.NavigateToGallery)
            // Once loaded the profile is live, so only a failed load needs another go.
            CoachHomeContract.Intent.Refresh -> if (_state.value.error != null) loadProfile()
        }
    }

    private fun emit(effect: CoachHomeContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun toggleAvailability() {
        // The other way from what the switch shows, which may be from earlier.
        val shown = _state.value.profile
        viewModelScope.launch {
            try {
                profileRepository.ensureLoaded()
                val profile = profileRepository.profile.value
                profileRepository.update(profile.copy(availabilitySet = !(shown ?: profile).availabilitySet))
                if (_state.value.error != null) loadProfile()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    CoachHomeContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't update availability",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
