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
 * ViewModel for the Verification Success Screen implementing MVI.
 */
class VerificationSuccessViewModel : ViewModel() {

    private val _state = MutableStateFlow(VerificationSuccessContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<VerificationSuccessContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: VerificationSuccessContract.Intent) {
        when (intent) {
            VerificationSuccessContract.Intent.OnContinueClick -> {
                viewModelScope.launch {
                    _state.update { it.copy(isLoading = true) }
                    delay(1000) // Mock final data sync
                    _state.update { it.copy(isLoading = false) }
                    _effect.emit(VerificationSuccessContract.Effect.NavigateToDashboard)
                }
            }
        }
    }
}
