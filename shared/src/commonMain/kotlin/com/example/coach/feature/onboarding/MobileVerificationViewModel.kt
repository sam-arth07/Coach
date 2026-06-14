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
 * ViewModel for the Mobile Verification Screen implementing MVI.
 */
class MobileVerificationViewModel : ViewModel() {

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
            delay(1500) // Mock network delay
            _state.update { it.copy(isLoading = false) }
            _effect.emit(MobileVerificationContract.Effect.MapsToOtp(_state.value.mobileNumber))
        }
    }
}
