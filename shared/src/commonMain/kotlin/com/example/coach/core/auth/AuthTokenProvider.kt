package com.example.coach.core.auth

/**
 * Supplies the current Clerk session JWT for the `Authorization: Bearer`
 * header, or null when signed out. The Clerk SDKs cache the short-lived JWT
 * and renew it themselves, so callers ask every time and never store it.
 */
interface AuthTokenProvider {
    /** [forceRefresh] skips the SDK's cache, for when the backend rejected the cached token. */
    suspend fun currentToken(forceRefresh: Boolean = false): String?
}

/** No signed-in session — used when [com.example.coach.core.network.NetworkConfig.useRemoteBackend] is off. */
class NoOpAuthTokenProvider : AuthTokenProvider {
    override suspend fun currentToken(forceRefresh: Boolean): String? = null
}
