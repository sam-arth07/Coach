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
        // Digits only. Length varies by country (a local number can be
        // anywhere from ~6 to ~12 digits depending on the selected country),
        // so this is a generic bound, not India's fixed 10 — precise
        // per-country length validation is out of scope for now.
        val filteredNumber = number.filter { it.isDigit() }.take(MAX_LOCAL_NUMBER_LENGTH)
        _state.update {
            it.copy(
                mobileNumber = filteredNumber,
                isSendOtpEnabled = filteredNumber.length in MIN_LOCAL_NUMBER_LENGTH..MAX_LOCAL_NUMBER_LENGTH && it.isTermsAccepted
            )
        }
    }

    private fun updateTermsAccepted(accepted: Boolean) {
        _state.update {
            it.copy(
                isTermsAccepted = accepted,
                isSendOtpEnabled = it.mobileNumber.length in MIN_LOCAL_NUMBER_LENGTH..MAX_LOCAL_NUMBER_LENGTH && accepted
            )
        }
    }

    private fun sendOtp() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val number = _state.value.mobileNumber
            val e164Number = toE164(number)
            try {
                phoneAuthClient.sendOtp(e164Number)
                _state.update { it.copy(isLoading = false) }
                // Pass the full E.164 number forward — VerifyOtp needs the
                // correct dial code too (for its own verify call), not just
                // the bare local digits.
                _effect.emit(MobileVerificationContract.Effect.MapsToOtp(e164Number))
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

    // Dial code comes from whatever country the user picked in the country
    // picker (default India, matching the previous hardcoded behavior) —
    // see backend-integration-handoff.md "Testing" for the India-only test
    // number if the auth provider's own config doesn't yet allow other
    // countries' SMS delivery.
    private fun toE164(localNumber: String) = "${_state.value.selectedCountry.dialCode}$localNumber"

    private companion object {
        const val MIN_LOCAL_NUMBER_LENGTH = 6
        const val MAX_LOCAL_NUMBER_LENGTH = 12
    }
}
