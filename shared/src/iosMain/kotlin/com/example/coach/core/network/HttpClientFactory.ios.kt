package com.example.coach.core.network

import com.example.coach.core.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun createPlatformHttpClient(authTokenProvider: AuthTokenProvider): HttpClient =
    HttpClient(Darwin) { configureCoachClient(authTokenProvider) }
