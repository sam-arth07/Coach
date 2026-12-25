package com.example.coach.core.network

import com.example.coach.core.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SessionAuthTest {
    private class Tokens(var cached: String?, var renewed: String? = cached) : AuthTokenProvider {
        override suspend fun currentToken(forceRefresh: Boolean): String? {
            if (forceRefresh) cached = renewed
            return cached
        }
    }

    private val sent = mutableListOf<String?>()

    private fun client(tokens: AuthTokenProvider, accepted: Set<String>) = HttpClient(
        MockEngine { request ->
            val header = request.headers[HttpHeaders.Authorization]
            sent += header
            val isAccepted = header?.removePrefix("Bearer ") in accepted
            respond("", if (isAccepted) HttpStatusCode.OK else HttpStatusCode.Unauthorized)
        }
    ) {
        expectSuccess = false
        install(SessionAuth) { tokenProvider = tokens }
    }

    @Test
    fun nextPersonNeverSendsThePreviousPersonsToken() = runTest {
        val tokens = Tokens("first")
        val client = client(tokens, accepted = setOf("first", "second"))
        client.get("/me")
        tokens.cached = "second"
        client.get("/me")
        assertEquals(listOf<String?>("Bearer first", "Bearer second"), sent)
    }

    @Test
    fun rejectedTokenIsRenewedOnce() = runTest {
        val client = client(Tokens("stale", renewed = "fresh"), accepted = setOf("fresh"))
        assertEquals(HttpStatusCode.OK, client.get("/me").status)
        assertEquals(listOf<String?>("Bearer stale", "Bearer fresh"), sent)
    }

    @Test
    fun gives401BackWhenRenewingDoesNotHelp() = runTest {
        val client = client(Tokens("bad", renewed = "alsoBad"), accepted = emptySet())
        assertEquals(HttpStatusCode.Unauthorized, client.get("/me").status)
        assertEquals(2, sent.size)
    }

    @Test
    fun signedOutRequestsCarryNoToken() = runTest {
        client(Tokens(null), accepted = emptySet()).get("/coaches")
        assertEquals(listOf<String?>(null), sent)
    }
}
