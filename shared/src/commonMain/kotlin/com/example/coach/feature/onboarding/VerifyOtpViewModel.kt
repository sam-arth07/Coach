package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.ClerkAuthException
import com.example.coach.core.auth.ClerkSessionBridge
import com.example.coach.core.auth.PhoneAuthClient
import com.example.coach.core.data.UserRepository
import com.example.coach.core.session.UserRole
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
    private val session: UserSessionRepository,
    private val phoneAuthClient: PhoneAuthClient,
    private val userRepository: UserRepository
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
            val phoneNumber = _state.value.phoneNumber
            val code = _state.value.otpCode
            try {
                val jwt = phoneAuthClient.verifyOtp(toE164(phoneNumber), code)
                // Belt-and-suspenders for iOS: Swift's own ClerkKit session
                // listener is the primary writer, but setting this here too
                // means the token is usable immediately, not after Swift's
                // async callback fires. No-op in effect on Android (its
                // AuthTokenProvider reads the Clerk Android SDK directly).
                ClerkSessionBridge.currentToken = jwt

                // Persist only once verified — profile screens read this from the session.
                session.setPhoneNumber(phoneNumber)
                syncRole()

                _state.update { it.copy(isLoading = false) }
                _effect.emit(VerifyOtpContract.Effect.MapsToVerificationSuccess)
            } catch (e: ClerkAuthException) {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(
                    VerifyOtpContract.Effect.ShowSnackbar(
                        e.message ?: "Invalid code",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    /**
     * Role selection is this backend's job, not Clerk's (see handoff doc
     * "Auth"). The role was already chosen on the Welcome screen, before
     * Clerk sign-in even started — record it now if this account doesn't
     * already have it (e.g. a returning user signing back in).
     */
    private suspend fun syncRole() {
        val chosenRole = session.activeRole.value ?: return
        if (chosenRole == UserRole.GUEST) return // guests never reach this screen, but stay defensive
        try {
            val existingRoles = userRepository.getRoles()
            if (chosenRole !in existingRoles) {
                userRepository.setRole(chosenRole)
            }
        } catch (e: Exception) {
            _effect.emit(
                VerifyOtpContract.Effect.ShowSnackbar(
                    "Signed in, but couldn't save your role — try again from your profile",
                    CoachSnackbarType.Error
                )
            )
        }
    }

    // India-only per the seed data/product scope today — see backend-integration-handoff.md "Testing".
    private fun toE164(localNumber: String) = "+91$localNumber"
}
