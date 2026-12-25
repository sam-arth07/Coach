package com.example.coach.core.auth

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

actual fun createAuthClient(scope: CoroutineScope): AuthClient = BridgedAuthClient(ClerkBridgeHolder.require())

actual fun createAuthTokenProvider(): AuthTokenProvider = BridgedAuthTokenProvider(ClerkBridgeHolder.require())

internal class BridgedAuthTokenProvider(private val bridge: ClerkBridge) : AuthTokenProvider {
    override suspend fun currentToken(forceRefresh: Boolean): String? =
        suspendCancellableCoroutine { continuation ->
            bridge.fetchToken(
                forceRefresh,
                object : ClerkTokenCallback {
                    override fun onToken(token: String?) = continuation.resume(token)
                }
            )
        }
}

/** [AuthClient] on top of the Swift [ClerkBridge]. */
internal class BridgedAuthClient(private val bridge: ClerkBridge) : AuthClient {

    private val _state = MutableStateFlow<AuthState>(AuthState.Restoring)
    override val state: StateFlow<AuthState> = _state.asStateFlow()

    init {
        bridge.start(object : ClerkStateListener {
            override fun onUnavailable() {
                _state.value = AuthState.Unavailable
            }

            override fun onSignedOut() {
                _state.value = AuthState.SignedOut
            }

            override fun onSignedIn(userId: String, phoneNumber: String?) {
                _state.value = AuthState.SignedIn(userId, phoneNumber)
            }
        })
    }

    override suspend fun sendOtp(phoneNumber: String) = await { bridge.sendOtp(phoneNumber, it) }

    override suspend fun resendOtp() = await { bridge.resendOtp(it) }

    override suspend fun verifyOtp(code: String) {
        await { bridge.verifyOtp(code, it) }
        withTimeoutOrNull(SESSION_TIMEOUT_MS) { state.first { it is AuthState.SignedIn } }
            ?: throw AuthException("Signed in, but the session didn't start. Please try again")
    }

    override suspend fun signOut() = await { bridge.signOut(it) }

    override suspend fun retryRestore() = await { bridge.retryRestore(it) }

    private suspend fun await(call: (ClerkCallback) -> Unit): Unit =
        suspendCancellableCoroutine { continuation ->
            call(object : ClerkCallback {
                override fun onComplete(errorMessage: String?) {
                    if (errorMessage == null) {
                        continuation.resume(Unit)
                    } else {
                        continuation.resumeWithException(AuthException(errorMessage))
                    }
                }
            })
        }

    private companion object {
        const val SESSION_TIMEOUT_MS = 10_000L
    }
}
