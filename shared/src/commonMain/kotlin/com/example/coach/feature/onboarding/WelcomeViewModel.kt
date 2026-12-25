package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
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
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(WelcomeContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<WelcomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        viewModelScope.launch {
            session.state.collect { sessionState ->
                val isSignedIn = sessionState is SessionState.Active || sessionState == SessionState.NeedsRole
                _state.update { it.copy(isSignedIn = isSignedIn) }
            }
        }
    }

    fun handleIntent(intent: WelcomeContract.Intent) {
        when (intent) {
            WelcomeContract.Intent.OnCoachClicked ->
                selectRole(UserRole.COACH, WelcomeContract.Effect.NavigateToCoachRegistration)
            WelcomeContract.Intent.OnCoacheeClicked ->
                selectRole(UserRole.COACHEE, WelcomeContract.Effect.NavigateToCoacheeRegistration)
            WelcomeContract.Intent.OnGuestClicked ->
                selectRole(UserRole.GUEST, WelcomeContract.Effect.NavigateToGuestHome)
            WelcomeContract.Intent.OnSignOutClicked -> _state.update { it.copy(isSignOutDialogOpen = true) }
            WelcomeContract.Intent.OnSignOutDismissed -> _state.update { it.copy(isSignOutDialogOpen = false) }
            WelcomeContract.Intent.OnSignOutConfirmed -> signOut()
            WelcomeContract.Intent.Refresh -> _state.update { it.copy(isLoading = false, error = null) }
        }
    }

    // No navigation effect on success: App follows SessionManager.signOuts.
    private fun signOut() {
        if (_state.value.isSigningOut) return
        viewModelScope.launch {
            _state.update { it.copy(isSignOutDialogOpen = false, isSigningOut = true) }
            try {
                session.signOut()
            } catch (e: AuthException) {
                _effect.emit(WelcomeContract.Effect.ShowSnackbar(e.message, CoachSnackbarType.Error))
            } finally {
                _state.update { it.copy(isSigningOut = false) }
            }
        }
    }

    private fun selectRole(role: UserRole, whenSignedOut: WelcomeContract.Effect) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                session.selectRole(role)
                val sessionState = session.state.value
                _effect.emit(
                    if (role != UserRole.GUEST && sessionState is SessionState.Active) {
                        WelcomeContract.Effect.SessionReady(sessionState)
                    } else {
                        whenSignedOut
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                _effect.emit(
                    WelcomeContract.Effect.ShowSnackbar(
                        "Couldn't update your account. Check your connection and try again",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
