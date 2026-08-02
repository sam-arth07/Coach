package com.example.coach.core.auth

actual fun createPhoneAuthClient(): PhoneAuthClient = BridgedPhoneAuthClient()

actual fun createAuthTokenProvider(): AuthTokenProvider = IosClerkAuthTokenProvider()

/** Reads the token Swift last pushed into [ClerkSessionBridge] — see docs/ios-clerk-integration.md. */
class IosClerkAuthTokenProvider : AuthTokenProvider {
    override suspend fun currentToken(): String? = ClerkSessionBridge.currentToken
}
