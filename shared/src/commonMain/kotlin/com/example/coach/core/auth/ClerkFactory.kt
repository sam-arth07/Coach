package com.example.coach.core.auth

import kotlinx.coroutines.CoroutineScope

/** [scope] must live as long as the process — it keeps [AuthClient.state] up to date. */
expect fun createAuthClient(scope: CoroutineScope): AuthClient

expect fun createAuthTokenProvider(): AuthTokenProvider
