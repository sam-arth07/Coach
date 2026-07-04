package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.UserSessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Welcome Onboarding Screen implementing MVI.
 */
class WelcomeViewModel(
    private val session: UserSessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WelcomeContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<WelcomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: WelcomeContract.Intent) {
        when (intent) {
            WelcomeContract.Intent.OnCoachClicked -> {
                viewModelScope.launch {
                    session.setActiveRole(UserRole.COACH)
                    setLoading(true)
                    delay(1000)
                    setLoading(false)
                    _effect.emit(WelcomeContract.Effect.NavigateToCoachRegistration)
                }
            }
            WelcomeContract.Intent.OnCoacheeClicked -> {
                viewModelScope.launch {
                    session.setActiveRole(UserRole.COACHEE)
                    setLoading(true)
                    delay(1000)
                    setLoading(false)
                    _effect.emit(WelcomeContract.Effect.NavigateToCoacheeRegistration)
                }
            }
            WelcomeContract.Intent.OnGuestClicked -> {
                viewModelScope.launch {
                    session.setActiveRole(UserRole.GUEST)
                    setLoading(true)
                    delay(1000)
                    setLoading(false)
                    _effect.emit(WelcomeContract.Effect.NavigateToGuestHome)
                }
            }
            WelcomeContract.Intent.Refresh -> {
                viewModelScope.launch {
                    setLoading(true)
                    delay(2000)
                    setLoading(false)
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        _state.update { it.copy(isLoading = loading, error = null) }
    }
}
