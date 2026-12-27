package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.UserRepository
import com.example.coach.core.link.coachPageUrl
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CoachReadyViewModel(
    profiles: CoachProfileRepository,
    private val users: UserRepository
) : ViewModel() {
    private val _state = MutableStateFlow(
        profiles.profile.value.let { CoachReadyContract.State(name = it.name, photoRef = it.photoRef) }
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachReadyContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: CoachReadyContract.Intent) {
        when (intent) {
            CoachReadyContract.Intent.OnShareClicked -> share()
            CoachReadyContract.Intent.OnDoneClicked ->
                viewModelScope.launch { _effect.emit(CoachReadyContract.Effect.NavigateBack) }
        }
    }

    private fun share() {
        if (_state.value.isPreparingShare) return
        _state.update { it.copy(isPreparingShare = true) }
        viewModelScope.launch {
            try {
                val text = "You can book sessions with me on Coach now: ${coachPageUrl(users.getId())}"
                _effect.emit(CoachReadyContract.Effect.ShareText(text))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    CoachReadyContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't get the link to your page",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isPreparingShare = false) }
            }
        }
    }
}
