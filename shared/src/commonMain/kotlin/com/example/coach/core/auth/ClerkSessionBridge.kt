package com.example.coach.core.auth

import kotlin.concurrent.Volatile

/**
 * iOS-only handoff point. ClerkKit (iOS) is a Swift SDK with no Kotlin/Native
 * binding, so the Shared framework can't call it directly the way androidMain
 * calls the Clerk Android SDK in-process. Instead, Swift owns the actual
 * ClerkKit session and pushes state into this object through the Shared
 * framework's public API (Kotlin `object`s/interfaces are exposed as
 * Objective-C singletons/protocols to Swift).
 *
 * Swift's responsibility, on every ClerkKit session change (sign-in,
 * token refresh, sign-out):
 *   ClerkSessionBridge.shared.currentToken = <session jwt, or nil on sign-out>
 *
 * See docs/ios-clerk-integration.md for the Swift-side implementation this
 * pairs with — untested here (no Mac in this environment).
 */
object ClerkSessionBridge {
    @Volatile
    var currentToken: String? = null

    /** Swift assigns this once at launch to a type implementing [PhoneAuthClient]. */
    @Volatile
    var phoneAuthImplementation: PhoneAuthClient? = null
}

/** iOS [PhoneAuthClient] — delegates to whatever Swift registered on [ClerkSessionBridge]. */
class BridgedPhoneAuthClient : PhoneAuthClient {
    override suspend fun sendOtp(phoneNumber: String) {
        val impl = ClerkSessionBridge.phoneAuthImplementation
            ?: throw ClerkAuthException("iOS Clerk bridge not wired — see docs/ios-clerk-integration.md")
        impl.sendOtp(phoneNumber)
    }

    override suspend fun verifyOtp(phoneNumber: String, code: String): String {
        val impl = ClerkSessionBridge.phoneAuthImplementation
            ?: throw ClerkAuthException("iOS Clerk bridge not wired — see docs/ios-clerk-integration.md")
        return impl.verifyOtp(phoneNumber, code)
    }
}
