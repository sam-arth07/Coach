package com.example.coach.core.auth

import com.clerk.api.Clerk
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.session.GetTokenOptions
import com.clerk.api.session.Session
import com.clerk.api.session.fetchToken
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.attemptFirstFactor
import com.clerk.api.signin.sendPhoneCode
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.attemptVerification
import com.clerk.api.signup.sendPhoneCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull

actual fun createAuthClient(scope: CoroutineScope): AuthClient = ClerkAuthClient(scope)

actual fun createAuthTokenProvider(): AuthTokenProvider = ClerkAuthTokenProvider()

class ClerkAuthTokenProvider : AuthTokenProvider {
    override suspend fun currentToken(forceRefresh: Boolean): String? {
        val session = Clerk.sessionFlow.value ?: return null
        return when (val result = session.fetchToken(GetTokenOptions(skipCache = forceRefresh))) {
            is ClerkResult.Success -> result.value.jwt
            is ClerkResult.Failure -> null
        }
    }
}

/**
 * Phone+OTP flow against the Clerk Android SDK (not the prebuilt `AuthView` —
 * that's Android-only Compose and would break the shared commonMain
 * onboarding UI used on both platforms).
 */
class ClerkAuthClient(scope: CoroutineScope) : AuthClient {

    private var pendingSignIn: SignIn? = null
    private var pendingSignUp: SignUp? = null

    override val state: StateFlow<AuthState> = combine(
        Clerk.isInitialized,
        Clerk.initializationError,
        Clerk.sessionFlow
    ) { initialized, error, _ ->
        // Read here rather than taken from the parameter: the three flows are
        // delivered independently, so "initialized" can arrive before the restored
        // session does, which would look like a sign-out. The SDK sets the session
        // before the flag, so by now this value is current.
        val session = Clerk.sessionFlow.value
        when {
            // Checked first: the SDK also drops back to "not initialized" when a
            // refresh fails offline, while the session itself is still good.
            session != null && session.status != Session.SessionStatus.PENDING -> AuthState.SignedIn(
                userId = session.user?.id ?: session.id,
                phoneNumber = session.user?.primaryPhoneNumber?.phoneNumber
            )
            initialized -> AuthState.SignedOut
            error != null -> AuthState.Unavailable
            else -> AuthState.Restoring
        }
    }.stateIn(scope, SharingStarted.Eagerly, AuthState.Restoring)

    override suspend fun sendOtp(phoneNumber: String) = clerkCall(COULD_NOT_SEND) {
        pendingSignIn = null
        pendingSignUp = null

        when (val result = SignIn.create(SignIn.CreateParams.Strategy.PhoneCode(identifier = phoneNumber))) {
            is ClerkResult.Success -> pendingSignIn = result.value
            is ClerkResult.Failure -> {
                val noAccountYet = result.error?.errors?.any { it.code == "form_identifier_not_found" } == true
                if (!noAccountYet) throw result.toAuthException(COULD_NOT_SEND)

                // Unlike a phone-code sign-in, creating a sign-up does not send
                // anything: the code has to be asked for separately.
                val signUp = SignUp.create(SignUp.CreateParams.Standard(phoneNumber = phoneNumber))
                    .orThrow(COULD_NOT_SEND)
                pendingSignUp = signUp.sendPhoneCode().orThrow(COULD_NOT_SEND)
            }
        }
    }

    override suspend fun resendOtp() = clerkCall(COULD_NOT_SEND) {
        val signIn = pendingSignIn
        val signUp = pendingSignUp
        when {
            signIn != null -> pendingSignIn = signIn.sendPhoneCode().orThrow(COULD_NOT_SEND)
            signUp != null -> pendingSignUp = signUp.sendPhoneCode().orThrow(COULD_NOT_SEND)
            else -> throw AuthException(NO_ATTEMPT)
        }
    }

    override suspend fun verifyOtp(code: String) = clerkCall(COULD_NOT_VERIFY) {
        val signIn = pendingSignIn
        val signUp = pendingSignUp
        val complete = when {
            signIn != null ->
                signIn
                    .attemptFirstFactor(SignIn.AttemptFirstFactorParams.PhoneCode(code = code))
                    .orThrow(COULD_NOT_VERIFY).status == SignIn.Status.COMPLETE
            signUp != null ->
                signUp
                    .attemptVerification(SignUp.AttemptVerificationParams.PhoneCode(code = code))
                    .orThrow(COULD_NOT_VERIFY).status == SignUp.Status.COMPLETE
            else -> throw AuthException(NO_ATTEMPT)
        }
        // The number was accepted but Clerk wants something this app has no
        // screen for (e.g. a required email or a second factor).
        if (!complete) throw AuthException("This account needs an extra sign-in step the app doesn't support yet")

        withTimeoutOrNull(SESSION_TIMEOUT_MS) { state.first { it is AuthState.SignedIn } }
            ?: throw AuthException("Signed in, but the session didn't start. Please try again")
        pendingSignIn = null
        pendingSignUp = null
    }

    override suspend fun signOut() = clerkCall("Couldn't sign out") {
        // The SDK clears this device's credentials even when the server call
        // fails, so a failure only matters if the session is still here.
        val result = Clerk.auth.signOut()
        if (result is ClerkResult.Failure && Clerk.sessionFlow.value != null) {
            throw result.toAuthException("Couldn't sign out")
        }
    }

    override suspend fun retryRestore() {
        if (!Clerk.reinitialize()) return
        combine(Clerk.isInitialized, Clerk.initializationError) { initialized, error ->
            initialized || error != null
        }.first { settled -> settled }
    }

    /** The SDK reports most failures as results but still throws a few; callers only see [AuthException]. */
    private inline fun clerkCall(fallback: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            if (e is CancellationException || e is AuthException) throw e
            throw AuthException(fallback, e)
        }
    }

    private fun <T : Any> ClerkResult<T, ClerkErrorResponse>.orThrow(fallback: String): T = when (this) {
        is ClerkResult.Success -> value
        is ClerkResult.Failure -> throw toAuthException(fallback)
    }

    private fun ClerkResult.Failure<ClerkErrorResponse>.toAuthException(fallback: String): AuthException {
        val clerkError = error?.errors?.firstOrNull()
        return AuthException(clerkError?.longMessage ?: clerkError?.message ?: fallback)
    }

    private companion object {
        const val SESSION_TIMEOUT_MS = 10_000L
        const val COULD_NOT_SEND = "Couldn't send the code. Check your connection and try again"
        const val COULD_NOT_VERIFY = "Couldn't check the code. Check your connection and try again"
        const val NO_ATTEMPT = "This code request has ended. Go back and enter your number again"
    }
}
