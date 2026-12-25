package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthClient
import com.example.coach.core.auth.AuthException
import com.example.coach.core.auth.OTP_LENGTH
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the OTP Verification Screen implementing MVI.
 */
class VerifyOtpViewModel(
    private val session: SessionManager,
    private val authClient: AuthClient
) : ViewModel() {

    private val _state = MutableStateFlow(VerifyOtpContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<VerifyOtpContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var timerJob: Job? = null

    /** Guards against Load re-firing when the route key recomposes. */
    private var loaded = false

    init {
        startResendTimer()
    }

    fun handleIntent(intent: VerifyOtpContract.Intent) {
        when (intent) {
            is VerifyOtpContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    _state.update { it.copy(phoneNumber = intent.phoneNumber) }
                }
            }
            is VerifyOtpContract.Intent.OnOtpChange -> {
                onOtpChange(intent.otp.filter { it in '0'..'9' }.take(OTP_LENGTH))
            }
            VerifyOtpContract.Intent.OnResendClick -> {
                resendOtp()
            }
            VerifyOtpContract.Intent.OnVerifyClick -> {
                verifyOtp()
            }
            VerifyOtpContract.Intent.OnCelebrationEnd -> {
                viewModelScope.launch {
                    _effect.emit(VerifyOtpContract.Effect.SessionResolved(session.state.value))
                }
            }
            VerifyOtpContract.Intent.OnBackClick -> {
                // Once signed in, or while that is happening, there is no way back to asking for a code.
                if (!_state.value.isVerified && !_state.value.isLoading) {
                    viewModelScope.launch { _effect.emit(VerifyOtpContract.Effect.NavigateBack) }
                }
            }
        }
    }

    private fun onOtpChange(otp: String) {
        // A text message can arrive while a typed code is being checked.
        if (_state.value.isLoading || _state.value.isVerified) return
        val isNewCode = otp != _state.value.otpCode
        _state.update { it.copy(otpCode = otp, isVerifyEnabled = otp.length == OTP_LENGTH) }
        // The last digit submits. After a wrong code, changing a digit does so again.
        if (isNewCode && otp.length == OTP_LENGTH) verifyOtp()
    }

    private fun startResendTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            _state.update { it.copy(isResendEnabled = false) }
            for (i in 30 downTo 1) {
                _state.update { it.copy(timerText = "New code in 0:${i.toString().padStart(2, '0')}") }
                delay(1000)
            }
            _state.update {
                it.copy(
                    timerText = "Send a new code",
                    isResendEnabled = true
                )
            }
        }
    }

    private fun resendOtp() {
        if (!_state.value.isResendEnabled || _state.value.isLoading) return
        viewModelScope.launch {
            // All before asking, because the new code can be filled in before the answer
            // comes. The old one no longer works, so don't leave it in the boxes.
            _state.update {
                it.copy(
                    otpCode = "",
                    isVerifyEnabled = false,
                    isResendEnabled = false,
                    timerText = "Sending a new code...",
                    codeRequest = it.codeRequest + 1
                )
            }
            try {
                authClient.resendOtp()
                startResendTimer()
                _effect.emit(VerifyOtpContract.Effect.ShowSnackbar("New code sent", CoachSnackbarType.Success))
            } catch (e: AuthException) {
                _state.update { it.copy(isResendEnabled = true, timerText = "Send a new code") }
                _effect.emit(VerifyOtpContract.Effect.ShowSnackbar(e.message, CoachSnackbarType.Error))
            }
        }
    }

    private fun verifyOtp() {
        if (_state.value.isLoading || _state.value.isVerified) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                authClient.verifyOtp(_state.value.otpCode)
                // SessionManager takes it from here: it saves the role picked on
                // the Welcome screen and finds out whether onboarding was done.
                val resolved = session.awaitSignedIn()
                val isActive = resolved is SessionState.Active
                _state.update { it.copy(isLoading = false, isVerified = isActive) }
                if (!isActive) _effect.emit(VerifyOtpContract.Effect.SessionResolved(resolved))
            } catch (e: AuthException) {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(VerifyOtpContract.Effect.ShowSnackbar(e.message, CoachSnackbarType.Error))
            }
        }
    }
}
