package com.example.coach.core.auth

import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.session.fetchToken
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.attemptFirstFactor
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.attemptVerification

actual fun createPhoneAuthClient(): PhoneAuthClient = ClerkPhoneAuthClient()

actual fun createAuthTokenProvider(): AuthTokenProvider = ClerkAuthTokenProvider()

class ClerkAuthTokenProvider : AuthTokenProvider {
    override suspend fun currentToken(): String? {
        val session = Clerk.sessionFlow.value ?: return null
        return when (val result = session.fetchToken()) {
            is ClerkResult.Success -> result.value.jwt
            is ClerkResult.Failure -> null
        }
    }
}

/**
 * Hand-rolled phone+OTP flow against the Clerk Android SDK (not the prebuilt
 * `AuthView` — that's Android-only Compose and would break the shared
 * commonMain onboarding UI used on both platforms). Falls back from SignIn
 * to SignUp when the phone number has no existing account yet.
 */
class ClerkPhoneAuthClient : PhoneAuthClient {

    private var pendingSignIn: SignIn? = null
    private var pendingSignUp: SignUp? = null

    override suspend fun sendOtp(phoneNumber: String) {
        pendingSignIn = null
        pendingSignUp = null

        when (val result = SignIn.create(SignIn.CreateParams.Strategy.PhoneCode(identifier = phoneNumber))) {
            is ClerkResult.Success -> pendingSignIn = result.value
            is ClerkResult.Failure -> {
                val notFound = result.error?.errors?.any { it.code == "form_identifier_not_found" } == true
                if (!notFound) throw ClerkAuthException(result.error?.errors?.firstOrNull()?.message ?: "Could not send OTP")

                when (val signUpResult = SignUp.create(SignUp.CreateParams.Standard(phoneNumber = phoneNumber))) {
                    is ClerkResult.Success -> pendingSignUp = signUpResult.value
                    is ClerkResult.Failure ->
                        throw ClerkAuthException(signUpResult.error?.errors?.firstOrNull()?.message ?: "Could not send OTP")
                }
            }
        }
    }

    override suspend fun verifyOtp(phoneNumber: String, code: String): String {
        val signedInSessionId = pendingSignIn?.let { signIn ->
            when (val result = signIn.attemptFirstFactor(SignIn.AttemptFirstFactorParams.PhoneCode(code = code))) {
                is ClerkResult.Success -> result.value.createdSessionId
                is ClerkResult.Failure -> throw ClerkAuthException(result.error?.errors?.firstOrNull()?.message ?: "Invalid code")
            }
        } ?: pendingSignUp?.let { signUp ->
            when (val result = signUp.attemptVerification(SignUp.AttemptVerificationParams.PhoneCode(code = code))) {
                is ClerkResult.Success -> result.value.createdSessionId
                is ClerkResult.Failure -> throw ClerkAuthException(result.error?.errors?.firstOrNull()?.message ?: "Invalid code")
            }
        } ?: throw ClerkAuthException("No sign-in in progress — request a new code")

        pendingSignIn = null
        pendingSignUp = null

        val session = Clerk.sessionFlow.value?.takeIf { it.id == signedInSessionId } ?: Clerk.sessionFlow.value
        val token = session?.let {
            when (val result = it.fetchToken()) {
                is ClerkResult.Success -> result.value.jwt
                is ClerkResult.Failure -> null
            }
        }
        return token ?: throw ClerkAuthException("Signed in but no session token available")
    }
}
