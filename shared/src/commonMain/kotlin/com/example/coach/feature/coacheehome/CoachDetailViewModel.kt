package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.UserSessionRepository
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Coach Detail Screen implementing MVI.
 */
class CoachDetailViewModel(
    private val coachRepository: CoachRepository,
    session: UserSessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        CoachDetailContract.State(isGuest = session.activeRole.value == UserRole.GUEST)
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachDetailContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var coachId: String? = null

    fun handleIntent(intent: CoachDetailContract.Intent) {
        when (intent) {
            is CoachDetailContract.Intent.Load -> {
                if (coachId != intent.coachId) {
                    coachId = intent.coachId
                    load(intent.coachId)
                }
            }
            CoachDetailContract.Intent.OnRequestSessionClicked -> {
                requestSession()
            }
            CoachDetailContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachDetailContract.Effect.NavigateBack)
                }
            }
            CoachDetailContract.Intent.Refresh -> {
                coachId?.let { load(it) }
            }
        }
    }

    private fun load(coachId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val coach = coachRepository.getCoachById(coachId)
            val categoryNames = if (coach != null) {
                val categories = coachRepository.getCategories()
                coach.categoryIds.mapNotNull { id -> categories.find { it.id == id }?.name }
            } else emptyList()
            _state.update {
                it.copy(
                    isLoading = false,
                    coach = coach,
                    categoryNames = categoryNames,
                    error = if (coach == null) "Coach not found" else null
                )
            }
        }
    }

    private fun requestSession() {
        viewModelScope.launch {
            if (_state.value.isGuest) {
                _effect.emit(
                    CoachDetailContract.Effect.ShowSnackbar(
                        "Sign up to request a session",
                        CoachSnackbarType.Warning
                    )
                )
                return@launch
            }
            _state.update { it.copy(isRequesting = true) }
            delay(800) // Mock request round-trip
            _state.update { it.copy(isRequesting = false) }
            _effect.emit(
                CoachDetailContract.Effect.ShowSnackbar(
                    "Request sent! The coach will get back to you.",
                    CoachSnackbarType.Success
                )
            )
        }
    }
}
