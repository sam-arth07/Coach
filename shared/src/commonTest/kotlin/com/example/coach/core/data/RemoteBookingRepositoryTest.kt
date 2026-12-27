package com.example.coach.core.data

import com.example.coach.core.auth.AuthState
import com.example.coach.core.auth.NoOpAuthTokenProvider
import com.example.coach.core.model.BookingHours
import com.example.coach.core.network.configureCoachClient
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteBookingRepositoryTest {

    private val requests = mutableListOf<String>()

    private fun TestScope.repository(): RemoteBookingRepository {
        val config = MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                requests += "${request.method.value} ${request.url.encodedPath}"
                val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                val body = if (request.method == HttpMethod.Get) "{\"items\":[],\"total\":0}" else "{}"
                respond(body, HttpStatusCode.OK, json)
            }
        }
        val store = InMemorySessionStore()
        val session = SessionManager(
            FakeAuthClient(AuthState.SignedIn("user-1", null)),
            FakeUserRepository(listOf(UserRole.COACH), setOf(UserRole.COACH)),
            store,
            backgroundScope
        )
        val client = HttpClient(MockEngine(config)) { configureCoachClient(NoOpAuthTokenProvider()) }
        return RemoteBookingRepository(client, AppVisibility().apply { onShown() }, SavedSessions(AccountCache(store, session)))
    }

    /** The meeting link and the address are on the sessions as well. */
    @Test
    fun savingTheHoursLoadsTheSessionsAgain() = runTest {
        val repository = repository()
        backgroundScope.launch { repository.upcoming(asCoach = true).collect {} }
        runCurrent()
        assertEquals(listOf("GET /me/bookings"), requests)

        repository.saveHours(BookingHours(meetingLink = "https://meet.google.com/abc-defg-hij"))
        runCurrent()
        assertEquals(listOf("GET /me/bookings", "PUT /me/booking-hours", "GET /me/bookings"), requests)
    }
}
