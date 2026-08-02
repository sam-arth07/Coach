package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.ClerkAuthException
import com.example.coach.core.auth.PhoneAuthClient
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
    private val phoneAuthClient: PhoneAuthClient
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
            is MobileVerificationContract.Intent.OnTermsAcceptedChange -> {
                updateTermsAccepted(intent.accepted)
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

    private fun updateMobileNumber(number: String) {
        // Filter to only digits and limit to 10
        val filteredNumber = number.filter { it.isDigit() }.take(10)
        _state.update { 
            it.copy(
                mobileNumber = filteredNumber,
                isSendOtpEnabled = filteredNumber.length == 10 && it.isTermsAccepted
            ) 
        }
    }

    private fun updateTermsAccepted(accepted: Boolean) {
        _state.update { 
            it.copy(
                isTermsAccepted = accepted,
                isSendOtpEnabled = it.mobileNumber.length == 10 && accepted
            ) 
        }
    }

    private fun sendOtp() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val number = _state.value.mobileNumber
            try {
                phoneAuthClient.sendOtp(toE164(number))
                _state.update { it.copy(isLoading = false) }
                _effect.emit(MobileVerificationContract.Effect.MapsToOtp(number))
            } catch (e: ClerkAuthException) {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(
                    MobileVerificationContract.Effect.ShowSnackbar(
                        e.message ?: "Could not send OTP",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    // India-only per the seed data/product scope today — see backend-integration-handoff.md "Testing".
    private fun toE164(localNumber: String) = "+91$localNumber"
}
