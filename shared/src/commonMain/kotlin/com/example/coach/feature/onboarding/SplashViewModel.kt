package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * ViewModel for the launch screen implementing MVI.
 */
class SplashViewModel(private val session: SessionManager) : ViewModel() {

    private val _state = MutableStateFlow(SplashContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SplashContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        viewModelScope.launch {
            session.state.collect { sessionState ->
                when (sessionState) {
                    SessionState.Restoring -> _state.value = SplashContract.State(isLoading = true)
                    SessionState.Unavailable -> _state.value = SplashContract.State(
                        isLoading = false,
                        error = "Couldn't connect. Check your internet connection and try again."
                    )
                    else -> {
                        // The session can resolve before the screen starts collecting.
                        _effect.subscriptionCount.first { it > 0 }
                        _effect.emit(SplashContract.Effect.SessionResolved(sessionState))
                    }
                }
            }
        }
    }

    fun handleIntent(intent: SplashContract.Intent) {
        when (intent) {
            SplashContract.Intent.OnRetryClicked -> viewModelScope.launch { session.retry() }
        }
    }
}
