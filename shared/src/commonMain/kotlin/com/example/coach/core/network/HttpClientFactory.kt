package com.example.coach.core.network

import com.example.coach.core.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

expect fun createPlatformHttpClient(authTokenProvider: AuthTokenProvider): HttpClient

/**
 * Unauthenticated client for talking directly to presigned S3/CDN URLs
 * (media upload/load) — must NOT carry the backend's Bearer token, that
 * would leak the Clerk session JWT to a third-party host and can break a
 * presigned URL's signature if an unexpected header is attached.
 */
fun createMediaHttpClient(): HttpClient = HttpClient {
    expectSuccess = false
    install(HttpTimeout) {
        requestTimeoutMillis = 30_000
        connectTimeoutMillis = 10_000
    }
}

/**
 * The hosted backend sleeps when nobody uses it and takes about a minute to
 * answer the request that wakes it.
 */
private const val BACKEND_WAKE_UP_MILLIS = 90_000L

/** Shared client config both platform engines install — see androidMain/iosMain HttpClientFactory actuals. */
fun HttpClientConfig<*>.configureCoachClient(authTokenProvider: AuthTokenProvider) {
    expectSuccess = false // we handle non-2xx ourselves via ApiCall.kt, not exceptions from the engine

    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
                isLenient = true
            }
        )
    }

    install(Logging) {
        level = LogLevel.INFO
    }

    install(HttpTimeout) {
        requestTimeoutMillis = BACKEND_WAKE_UP_MILLIS
        // Nothing arrives while it wakes, and the engines' own limits are shorter.
        socketTimeoutMillis = BACKEND_WAKE_UP_MILLIS
        connectTimeoutMillis = 10_000
    }

    install(SessionAuth) { tokenProvider = authTokenProvider }

    defaultRequest {
        url(NetworkConfig.baseUrl)
        contentType(ContentType.Application.Json)
    }
}
