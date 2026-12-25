package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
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
        loadProfile()
        viewModelScope.launch {
            queriesRepository.coachStats().collect { stats -> _state.update { it.copy(stats = stats) } }
        }
        viewModelScope.launch {
            bookingRepository.upcoming(asCoach = true).collect { result ->
                result
                    .onSuccess { sessions -> _state.update { it.copy(sessions = sessions, sessionsFailed = false) } }
                    .onFailure { _state.update { it.copy(sessionsFailed = true) } }
            }
        }
        // Nudge the coach toward completion on every visit to this screen.
        // A fresh ViewModel is created per navigation entry, so this fires on
        // each return to home. Wait for a subscriber before emitting —
        // SharedFlow(replay = 0) drops emissions that happen before the
        // screen's effect collector attaches.
        viewModelScope.launch {
            _effect.subscriptionCount.first { it > 0 }
            val profile = _state.mapNotNull { it.profile }.first()
            if (!profile.isComplete) {
                _effect.emit(
                    CoachHomeContract.Effect.ShowSnackbar(
                        "Your profile is ${profile.completionPercent}% complete — finish it to reach more coachees"
                    )
                )
            }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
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
            CoachHomeContract.Intent.OnEditProfileClicked -> emit(CoachHomeContract.Effect.NavigateToEditProfile(null))
            CoachHomeContract.Intent.OnProfileClicked -> emit(CoachHomeContract.Effect.NavigateToCoachProfile)
            CoachHomeContract.Intent.OnAvailabilityToggled -> toggleAvailability()
            CoachHomeContract.Intent.OnQueriesClicked -> emit(CoachHomeContract.Effect.NavigateToQueries)
            CoachHomeContract.Intent.OnSessionHoursClicked -> emit(CoachHomeContract.Effect.NavigateToSessionHours)
            is CoachHomeContract.Intent.OnSessionClicked ->
                emit(CoachHomeContract.Effect.NavigateToSession(intent.bookingId))
            CoachHomeContract.Intent.OnAllSessionsClicked -> emit(CoachHomeContract.Effect.NavigateToSessions)
            CoachHomeContract.Intent.OnGalleryClicked -> emit(CoachHomeContract.Effect.NavigateToGallery)
            // Once loaded the profile is live, so only a failed load needs another go.
            CoachHomeContract.Intent.Refresh -> if (_state.value.error != null) loadProfile()
        }
    }

    private fun emit(effect: CoachHomeContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun toggleAvailability() {
        viewModelScope.launch {
            try {
                profileRepository.ensureLoaded()
                val profile = profileRepository.profile.value
                profileRepository.update(profile.copy(availabilitySet = !profile.availabilitySet))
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
