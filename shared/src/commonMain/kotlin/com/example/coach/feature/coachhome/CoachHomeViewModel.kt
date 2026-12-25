package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.QueriesRepository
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
    private val profileImageRepository: ProfileImageRepository
) : ViewModel() {

    /** Last resolved photo ref — avoids re-fetching bytes on unrelated profile updates. */
    private var loadedPhotoRef: String? = null

    private val _state = MutableStateFlow(CoachHomeContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        loadProfile()
        // Live inbox numbers for the stats row.
        viewModelScope.launch {
            queriesRepository.threads(asCoach = true).collect { threads ->
                _state.update {
                    it.copy(
                        requestCount = threads.size,
                        unreadCount = threads.count { t -> t.unread }
                    )
                }
            }
        }
        // Reply rate — a coarse, computed-on-load stat (PRD explicitly rules
        // out a live time-to-reply ticker). Computed once per screen visit
        // rather than inside the live threads subscription above, since that
        // would re-scan every thread's message history on each inbox change.
        viewModelScope.launch {
            loadReplyRate()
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
                val ref = profile.photoRef
                if (ref != null && ref != loadedPhotoRef) {
                    loadedPhotoRef = ref
                    val bytes = profileImageRepository.load(ref)
                    _state.update { it.copy(photoBytes = bytes) }
                }
            }
        }
    }

    /**
     * % of the coach's threads that have at least one coach-sent message.
     * [QueryThread] carries no "has the coach replied" flag, so each thread's
     * messages are checked individually — a one-time batch scan, not a
     * subscription, per the PRD's "coarse rate, not a live ticker" stance.
     */
    private suspend fun loadReplyRate() {
        val threads = queriesRepository.threads(asCoach = true).value
        if (threads.isEmpty()) {
            _state.update { it.copy(replyRatePercent = null) }
            return
        }
        val repliedCount = runCatching {
            threads.count { thread -> queriesRepository.hasCoachReplied(thread.id) }
        }.getOrNull() ?: return // leave the last known rate rather than show a wrong 0%
        val percent = repliedCount * 100 / threads.size
        _state.update { it.copy(replyRatePercent = percent) }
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
