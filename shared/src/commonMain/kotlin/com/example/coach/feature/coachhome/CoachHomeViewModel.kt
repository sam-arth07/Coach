package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Inbox
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val STATS_RETRY_MS = 10_000L

/**
 * ViewModel for the Coach Home Screen implementing MVI.
 */
class CoachHomeViewModel(
    private val profileRepository: CoachProfileRepository,
    private val queriesRepository: QueriesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CoachHomeContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        loadProfile()
        viewModelScope.launch { followStats() }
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

    /** The numbers can only change when the inbox does, so they are fetched again then. */
    private suspend fun followStats() {
        queriesRepository.inbox(asCoach = true).filterIsInstance<Inbox.Loaded>().collectLatest {
            flow { emit(queriesRepository.coachStats()) }
                .retryWhen { _, _ ->
                    delay(STATS_RETRY_MS)
                    true
                }
                .collect { stats -> _state.update { it.copy(stats = stats) } }
        }
    }

    fun handleIntent(intent: CoachHomeContract.Intent) {
        when (intent) {
            is CoachHomeContract.Intent.OnChecklistItemClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachHomeContract.Effect.NavigateToEditProfile(intent.section))
                }
            }
            CoachHomeContract.Intent.OnEditProfileClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachHomeContract.Effect.NavigateToEditProfile(null))
                }
            }
            CoachHomeContract.Intent.OnProfileClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachHomeContract.Effect.NavigateToCoachProfile)
                }
            }
            CoachHomeContract.Intent.OnAvailabilityToggled -> {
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
            CoachHomeContract.Intent.OnQueriesClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachHomeContract.Effect.NavigateToQueries)
                }
            }
            CoachHomeContract.Intent.OnGalleryClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachHomeContract.Effect.NavigateToGallery)
                }
            }
            CoachHomeContract.Intent.Refresh -> {
                // Once loaded the profile is live, so only a failed load needs another go.
                if (_state.value.error != null) loadProfile()
            }
        }
    }
}
