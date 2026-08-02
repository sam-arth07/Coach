package com.example.coach.core.auth

/**
 * Supplies the current Clerk session JWT for the `Authorization: Bearer`
 * header — null when signed out. Android reads the Clerk Android SDK's
 * session state directly; iOS has no accessible Kotlin binding into
 * ClerkKit (Swift-only), so [ClerkSessionBridge] is the handoff point Swift
 * writes into. See docs/ios-clerk-integration.md.
 */
interface AuthTokenProvider {
    suspend fun currentToken(): String?
}

/** No signed-in session — used when [com.example.coach.core.network.NetworkConfig.useRemoteBackend] is off. */
class NoOpAuthTokenProvider : AuthTokenProvider {
    override suspend fun currentToken(): String? = null
}
