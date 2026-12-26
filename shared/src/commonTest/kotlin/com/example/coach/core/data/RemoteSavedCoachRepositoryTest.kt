package com.example.coach.core.data

import com.example.coach.core.auth.AuthState
import com.example.coach.core.auth.NoOpAuthTokenProvider
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.network.configureCoachClient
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteSavedCoachRepositoryTest {

    private fun coach(id: String) = Coach(
        id = id,
        name = id,
        categoryIds = emptyList(),
        deliveryMode = DeliveryMode.BOTH,
        pricePerSession = 500,
        experienceYears = 1,
        bio = ""
    )

    private val requests = mutableListOf<String>()
    private val time = TestTimeSource()
    private var list = listOf(coach("a"))
    private var listStatus = HttpStatusCode.OK
    private var answer = CompletableDeferred<HttpStatusCode>()
    private val auth = FakeAuthClient(AuthState.SignedIn("user-1", null))

    private fun TestScope.repository(): RemoteSavedCoachRepository {
        val config = MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                if (request.method == HttpMethod.Get) {
                    respond(Json.encodeToString(list), listStatus, json)
                } else {
                    requests += "${request.method.value} ${request.url.encodedPath}"
                    respond("", answer.await())
                }
            }
        }
        val session = SessionManager(
            auth,
            FakeUserRepository(listOf(UserRole.COACHEE), setOf(UserRole.COACHEE)),
            InMemorySessionStore(),
            backgroundScope
        )
        val client = HttpClient(MockEngine(config)) { configureCoachClient(NoOpAuthTokenProvider()) }
        return RemoteSavedCoachRepository(client, session, backgroundScope, time).also { runCurrent() }
    }

    private suspend fun RemoteSavedCoachRepository.ids() = saved.first().map { it.id }

    @Test
    fun aTapShowsAtOnceAndSurvivesLeavingTheScreen() = runTest {
        val repository = repository()
        val screen = launch { repository.setSaved(coach("b"), isSaved = true) }
        runCurrent()
        assertEquals(listOf("b", "a"), repository.ids())

        screen.cancel()
        answer.complete(HttpStatusCode.NoContent)
        runCurrent()
        assertEquals(listOf("PUT /me/saved-coaches/b"), requests)
        assertEquals(listOf("b", "a"), repository.ids())
    }

    @Test
    fun aFailedChangeIsTakenBack() = runTest {
        val repository = repository()
        val result = async { runCatching { repository.setSaved(coach("a"), isSaved = false) } }
        runCurrent()
        assertEquals(emptyList(), repository.ids())

        answer.complete(HttpStatusCode.InternalServerError)
        assertTrue(result.await().isFailure)
        assertEquals(listOf("a"), repository.ids())
    }

    @Test
    fun nobodyElseSeesTheList() = runTest {
        val repository = repository()
        val tap = launch { runCatching { repository.setSaved(coach("b"), isSaved = true) } }
        runCurrent()
        auth.signOut()
        runCurrent()
        assertEquals(emptyList(), repository.ids())

        answer.complete(HttpStatusCode.NoContent)
        tap.join()
        assertEquals(emptyList(), repository.ids())
    }

    @Test
    fun aTapThatWaitedIsNotSentForTheNextPerson() = runTest {
        val repository = repository()
        val first = launch { repository.setSaved(coach("b"), isSaved = true) }
        val second = launch { repository.setSaved(coach("c"), isSaved = true) }
        runCurrent()
        auth.state.value = AuthState.SignedIn("user-2", null)
        runCurrent()

        answer.complete(HttpStatusCode.NoContent)
        first.join()
        second.join()
        assertEquals(listOf("PUT /me/saved-coaches/b"), requests)
        assertEquals(listOf("a"), repository.ids())
    }

    @Test
    fun aListThatFailedToLoadCanBeLoadedAgain() = runTest {
        listStatus = HttpStatusCode.InternalServerError
        val repository = repository()
        assertEquals(emptyList(), repository.ids())

        listStatus = HttpStatusCode.OK
        repository.refresh()
        assertEquals(listOf("a"), repository.ids())
    }

    @Test
    fun anOldListIsReplacedAndKeptIfThatFails() = runTest {
        val repository = repository()
        list = listOf(coach("a").copy(pricePerSession = 900))
        repository.refresh()
        assertEquals(500, repository.saved.first().single().pricePerSession)

        time += 1.minutes
        repository.refresh()
        assertEquals(900, repository.saved.first().single().pricePerSession)

        time += 1.minutes
        listStatus = HttpStatusCode.InternalServerError
        assertTrue(runCatching { repository.refresh() }.isFailure)
        assertEquals(900, repository.saved.first().single().pricePerSession)
    }
}
