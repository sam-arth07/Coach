package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class YourNameViewModel(
    session: SessionManager,
    private val coachProfiles: CoachProfileRepository,
    private val coacheeProfiles: CoacheeProfileRepository
) : ViewModel() {
    private val isCoach = session.activeRole == UserRole.COACH

    private val _state = MutableStateFlow(YourNameContract.State(isCoach = isCoach))
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<YourNameContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        // Whoever left during onboarding may have given it before. If it can't be loaded, they type it again.
        viewModelScope.launch {
            runCatching { loadName() }.onSuccess { saved ->
                _state.update { if (it.name.isEmpty()) it.copy(name = saved) else it }
            }
        }
    }

    fun handleIntent(intent: YourNameContract.Intent) {
        when (intent) {
            is YourNameContract.Intent.OnNameChanged ->
                _state.update { if (it.isSaving) it else it.copy(name = intent.name.take(MAX_NAME_LENGTH)) }
            YourNameContract.Intent.OnContinueClicked -> save()
            YourNameContract.Intent.OnBackClicked ->
                viewModelScope.launch { _effect.emit(YourNameContract.Effect.NavigateBack) }
        }
    }

    private suspend fun loadName(): String {
        if (!isCoach) {
            coacheeProfiles.ensureLoaded()
            return coacheeProfiles.profile.value.name
        }
        coachProfiles.ensureLoaded()
        // What a coach is called until they say otherwise.
        return coachProfiles.profile.value.name.takeIf { it != CoachProfile().name }.orEmpty()
    }

    private fun save() {
        if (!_state.value.canContinue) return
        val name = _state.value.name.trim()
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                // Loaded first: the name is added to the existing profile.
                if (isCoach) {
                    coachProfiles.ensureLoaded()
                    coachProfiles.update(coachProfiles.profile.value.copy(name = name))
                } else {
                    coacheeProfiles.ensureLoaded()
                    coacheeProfiles.update(coacheeProfiles.profile.value.copy(name = name))
                }
                _state.update { it.copy(isSaving = false) }
                _effect.emit(YourNameContract.Effect.NavigateToPhoto)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _effect.emit(
                    YourNameContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't save your name. Please try again",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
