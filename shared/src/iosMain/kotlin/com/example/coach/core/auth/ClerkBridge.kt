package com.example.coach.core.auth

/**
 * Implemented in Swift (`iosApp/iosApp/ClerkAuthBridge.swift`). ClerkKit is a
 * Swift-only SDK that Kotlin/Native can't call, so Swift drives it and reports
 * back through these callbacks. Plain callbacks rather than `suspend` functions,
 * so error text crosses the language boundary as an ordinary string.
 *
 * Each call must invoke its callback exactly once, on any thread.
 */
interface ClerkBridge {
    /** Called once. Report the current state, then every later change, to [listener]. */
    fun start(listener: ClerkStateListener)
    fun retryRestore(callback: ClerkCallback)
    fun sendOtp(phoneNumber: String, callback: ClerkCallback)
    fun resendOtp(callback: ClerkCallback)
    fun verifyOtp(code: String, callback: ClerkCallback)
    fun signOut(callback: ClerkCallback)
    fun fetchToken(forceRefresh: Boolean, callback: ClerkTokenCallback)
}

interface ClerkStateListener {
    fun onUnavailable()
    fun onSignedOut()
    fun onSignedIn(userId: String, phoneNumber: String?)
}

interface ClerkCallback {
    /** [errorMessage] is null on success, otherwise text fit to show to the user. */
    fun onComplete(errorMessage: String?)
}

interface ClerkTokenCallback {
    fun onToken(token: String?)
}

/** Holds the Swift implementation. Install it in `iOSApp.init`, before the first screen is created. */
object ClerkBridgeHolder {
    private var bridge: ClerkBridge? = null

    fun install(bridge: ClerkBridge) {
        this.bridge = bridge
    }

    internal fun require(): ClerkBridge =
        bridge ?: error("ClerkBridgeHolder.install was not called — see docs/ios-clerk-integration.md")
}
