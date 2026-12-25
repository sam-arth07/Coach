package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the Verification Success Screen implementing MVI.
 */
class VerificationSuccessViewModel(session: SessionManager) : ViewModel() {

    private val _state = MutableStateFlow(
        VerificationSuccessContract.State(
            needsPhoto = (session.state.value as? SessionState.Active)?.account?.isOnboarded != true
        )
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<VerificationSuccessContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: VerificationSuccessContract.Intent) {
        when (intent) {
            VerificationSuccessContract.Intent.OnContinueClick -> {
                viewModelScope.launch {
                    _effect.emit(VerificationSuccessContract.Effect.NavigateToDashboard)
                }
            }
        }
    }
}
