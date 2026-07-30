package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.UserSessionRepository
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
    private val session: UserSessionRepository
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
                val filteredOtp = intent.otp.filter { it.isDigit() }.take(6)
                _state.update { 
                    it.copy(
                        otpCode = filteredOtp,
                        isVerifyEnabled = filteredOtp.length == 6
                    ) 
                }
            }
            VerifyOtpContract.Intent.OnResendClick -> {
                if (_state.value.isResendEnabled) {
                    startResendTimer()
                    viewModelScope.launch {
                        _effect.emit(VerifyOtpContract.Effect.ShowSnackbar("OTP Resent successfully", CoachSnackbarType.Success))
                    }
                }
            }
            VerifyOtpContract.Intent.OnVerifyClick -> {
                verifyOtp()
            }
            VerifyOtpContract.Intent.Refresh -> {
                viewModelScope.launch {
                    _state.update { it.copy(isLoading = true, error = null) }
                    delay(1000)
                    _state.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun startResendTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            _state.update { it.copy(isResendEnabled = false) }
            for (i in 30 downTo 1) {
                _state.update { it.copy(timerText = "Resend OTP in 00:${i.toString().padStart(2, '0')}s") }
                delay(1000)
            }
            _state.update { 
                it.copy(
                    timerText = "Resend OTP",
                    isResendEnabled = true
                ) 
            }
        }
    }

    private fun verifyOtp() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            delay(1500) // Mock network call
            _state.update { it.copy(isLoading = false) }
            // Persist only once verified — profile screens read this from the session.
            session.setPhoneNumber(_state.value.phoneNumber)
            _effect.emit(VerifyOtpContract.Effect.MapsToVerificationSuccess)
        }
    }
}
