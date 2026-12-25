package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Landing Screen implementing MVI.
 */
class LandingViewModel : ViewModel() {

    private val _state = MutableStateFlow(LandingContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<LandingContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: LandingContract.Intent) {
        when (intent) {
            LandingContract.Intent.GetStartedClicked -> {
                viewModelScope.launch {
                    _effect.emit(LandingContract.Effect.NavigateToOnboarding)
                }
            }
            LandingContract.Intent.Refresh -> {
                viewModelScope.launch {
                    _state.update { it.copy(isLoading = true, error = null) }
                    delay(2000) // Mock loading
                    _state.update { it.copy(isLoading = false) }
                }
            }
        }
    }
}
