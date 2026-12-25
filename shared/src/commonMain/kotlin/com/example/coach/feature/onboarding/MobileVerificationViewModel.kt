package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthClient
import com.example.coach.core.auth.AuthException
import com.example.coach.core.model.isPlusFirst
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Mobile Verification Screen implementing MVI.
 */
class MobileVerificationViewModel(
    private val authClient: AuthClient
) : ViewModel() {

    private val _state = MutableStateFlow(MobileVerificationContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<MobileVerificationContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: MobileVerificationContract.Intent) {
        when (intent) {
            is MobileVerificationContract.Intent.OnMobileNumberChange -> {
                updateMobileNumber(intent.number)
            }
            MobileVerificationContract.Intent.OnCountryClicked -> {
                _state.update { it.copy(isCountryPickerOpen = true) }
            }
            is MobileVerificationContract.Intent.OnCountrySelected -> {
                _state.update { it.copy(selectedCountry = intent.country, isCountryPickerOpen = false) }
            }
            MobileVerificationContract.Intent.OnCountryPickerDismissed -> {
                _state.update { it.copy(isCountryPickerOpen = false) }
            }
            is MobileVerificationContract.Intent.OnTermsAcceptedChange -> {
                _state.update { it.copy(isTermsAccepted = intent.accepted) }
            }
            MobileVerificationContract.Intent.OnSendOtpClick -> {
                sendOtp()
            }
            MobileVerificationContract.Intent.OnTermsClick -> {
                viewModelScope.launch {
                    _effect.emit(MobileVerificationContract.Effect.ShowSnackbar("Terms & Conditions Clicked"))
                }
            }
            MobileVerificationContract.Intent.OnPrivacyPolicyClick -> {
                viewModelScope.launch {
                    _effect.emit(MobileVerificationContract.Effect.ShowSnackbar("Privacy Policy Clicked"))
                }
            }
            MobileVerificationContract.Intent.Refresh -> {
                viewModelScope.launch {
                    _state.update { it.copy(isLoading = true, error = null) }
                    delay(1000)
                    _state.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    // Kept as typed, "+" included; Country.toE164 works out the number to send to.
    private fun updateMobileNumber(number: String) {
        val digits = number.filter { it in '0'..'9' }
        val filtered = if (number.isPlusFirst()) "+$digits" else digits
        _state.update { it.copy(mobileNumber = filtered.take(MAX_INPUT_LENGTH)) }
    }

    private fun sendOtp() {
        if (_state.value.isLoading) return
        val e164Number = _state.value.e164Number ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                authClient.sendOtp(e164Number)
                _state.update { it.copy(isLoading = false) }
                // Pass the full E.164 number forward — VerifyOtp needs the
                // dial code too, not just the bare local digits.
                _effect.emit(MobileVerificationContract.Effect.MapsToOtp(e164Number))
            } catch (e: AuthException) {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(
                    MobileVerificationContract.Effect.ShowSnackbar(
                        e.message,
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    private companion object {
        /** The longest E.164 number with its "+", and room for a leading "00". */
        const val MAX_INPUT_LENGTH = 18
    }
}
