package com.example.coach.core.auth

/**
 * Drives Clerk's phone+OTP sign-in directly — this backend never sees the
 * OTP or issues its own session token (see backend-integration-handoff.md
 * "Auth"). Backed by the real Clerk Android SDK on Android; on iOS,
 * ClerkKit is Swift-only and unreachable from Kotlin/Native, so the
 * implementation delegates to whatever Swift registers on
 * [ClerkPhoneAuthBridge] — see docs/ios-clerk-integration.md.
 */
interface PhoneAuthClient {
    /** Sends (or resends) the OTP to [phoneNumber]. Clerk owns rate-limiting server-side. */
    suspend fun sendOtp(phoneNumber: String)

    /** Verifies [code], returns the new session's JWT on success. */
    suspend fun verifyOtp(phoneNumber: String, code: String): String
}

class ClerkAuthException(message: String) : Exception(message)

/** Mirrors the original fake `delay(1500)` + unconditional-success behavior, for [com.example.coach.core.network.NetworkConfig.useRemoteBackend] off. */
class MockPhoneAuthClient : PhoneAuthClient {
    override suspend fun sendOtp(phoneNumber: String) {
        kotlinx.coroutines.delay(1500)
    }

    override suspend fun verifyOtp(phoneNumber: String, code: String): String {
        kotlinx.coroutines.delay(1500)
        return "mock-jwt"
    }
}
