package com.example.coach.core.network

import com.example.coach.core.auth.AuthTokenProvider
import com.example.coach.core.auth.NoOpAuthTokenProvider
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

class SessionAuthConfig {
    var tokenProvider: AuthTokenProvider = NoOpAuthTokenProvider()
}

/**
 * Sends the current session token with every request, and retries once with a
 * new one if the backend answers 401.
 *
 * Used instead of Ktor's `Auth` plugin because that one keeps the first token
 * it loads until a request fails, which would go on sending the previous
 * person's token after someone else signs in. Clerk already caches the token.
 */
val SessionAuth = createClientPlugin("SessionAuth", ::SessionAuthConfig) {
    val tokenProvider = pluginConfig.tokenProvider

    on(Send) { request ->
        val token = tokenProvider.currentToken()
        if (token != null) request.headers[HttpHeaders.Authorization] = "Bearer $token"
        val call = proceed(request)

        if (token == null || call.response.status != HttpStatusCode.Unauthorized) return@on call
        val renewed = tokenProvider.currentToken(forceRefresh = true)
        if (renewed == null || renewed == token) return@on call
        request.headers[HttpHeaders.Authorization] = "Bearer $renewed"
        proceed(request)
    }
}
