package com.example.coach.core.auth

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the auth provider currently knows about the person holding the phone. */
sealed interface AuthState {
    /** The saved session is still being read. Not the same as signed out. */
    data object Restoring : AuthState

    /** The provider couldn't be reached, so it is unknown whether a session exists. */
    data object Unavailable : AuthState

    data object SignedOut : AuthState

    data class SignedIn(val userId: String, val phoneNumber: String?) : AuthState
}

/**
 * Phone + OTP sign-in and session lifetime, owned by Clerk. Our backend never
 * sees the OTP and never issues tokens (see backend-integration-handoff.md
 * "Auth"). Android talks to the Clerk Android SDK directly; iOS goes through
 * the Swift bridge described in docs/ios-clerk-integration.md.
 *
 * Every suspend function throws [AuthException] on failure.
 */
interface AuthClient {
    val state: StateFlow<AuthState>

    /** Sends the first code to [phoneNumber] (E.164), creating the account if there is none. */
    suspend fun sendOtp(phoneNumber: String)

    /** Sends a new code for the attempt [sendOtp] started. */
    suspend fun resendOtp()

    /** Returns once the new session is in place and [state] is [AuthState.SignedIn]. */
    suspend fun verifyOtp(code: String)

    suspend fun signOut()

    /** Tries again after [AuthState.Unavailable]. Returns when [state] has settled. */
    suspend fun retryRestore()
}

/** [message] is always fit to show to the user. */
class AuthException(override val message: String, cause: Throwable? = null) : Exception(message, cause)

/** For [com.example.coach.core.network.NetworkConfig.useRemoteBackend] off: accepts any code. */
class MockAuthClient : AuthClient {
    private val _state = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val state: StateFlow<AuthState> = _state.asStateFlow()

    private var pendingNumber: String? = null

    override suspend fun sendOtp(phoneNumber: String) {
        delay(500)
        pendingNumber = phoneNumber
    }

    override suspend fun resendOtp() = delay(500)

    override suspend fun verifyOtp(code: String) {
        delay(500)
        _state.value = AuthState.SignedIn(userId = "mock-user", phoneNumber = pendingNumber)
    }

    override suspend fun signOut() {
        _state.value = AuthState.SignedOut
    }

    override suspend fun retryRestore() = Unit
}
