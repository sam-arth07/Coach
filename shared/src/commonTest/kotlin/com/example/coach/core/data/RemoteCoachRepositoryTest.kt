package com.example.coach.core.data

import com.example.coach.core.auth.NoOpAuthTokenProvider
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.configureCoachClient
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.UserRole
import com.example.coach.feature.booking.signedInAs
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RemoteCoachRepositoryTest {
    private fun coach(id: Int) = Coach(
        id = "$id",
        name = "Coach $id",
        categoryIds = emptyList(),
        deliveryMode = DeliveryMode.BOTH,
        pricePerSession = 500,
        experienceYears = 1,
        bio = ""
    )

    private val requests = mutableListOf<String>()

    private fun TestScope.repository(page: (offset: Int) -> PagedResponse<Coach>): RemoteCoachRepository {
        val engine = MockEngine { request ->
            requests += request.url.encodedPathAndQuery
            val answer = page(request.url.parameters["offset"]?.toInt() ?: 0)
            respond(
                Json.encodeToString(answer),
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
        val client = HttpClient(engine) { configureCoachClient(NoOpAuthTokenProvider()) }
        return RemoteCoachRepository(client, AccountCache(InMemorySessionStore(), signedInAs(UserRole.COACHEE)))
    }

    @Test
    fun keepsTheFirstCoachesOnThePhone() = runTest {
        val all = List(40, ::coach)
        val repository = repository { PagedResponse(all, all.size) }
        assertEquals(emptyList(), repository.savedCoaches())

        repository.getRankedCoaches("music")
        assertEquals(emptyList(), repository.savedCoaches())

        repository.getRankedCoaches(null)
        assertEquals(all.take(MAX_CACHED), repository.savedCoaches())
    }

    @Test
    fun coachesPastTheFirstPageAreLoadedToo() = runTest {
        val all = List(150, ::coach)
        val repository = repository { offset -> PagedResponse(all.drop(offset).take(100), all.size) }

        assertEquals(all, repository.getRankedCoaches("music"))
        assertEquals(
            listOf(
                "/coaches/ranked?categoryId=music&limit=100&offset=0",
                "/coaches/ranked?categoryId=music&limit=100&offset=100"
            ),
            requests
        )
    }

    @Test
    fun aCoachWhoMovedToTheNextPageIsListedOnce() = runTest {
        val repository = repository { offset ->
            PagedResponse(if (offset == 0) List(100, ::coach) else listOf(coach(99), coach(100)), total = 102)
        }

        assertEquals(List(101) { "$it" }, repository.getRankedCoaches(null).map { it.id })
    }

    @Test
    fun aListThatGotShorterMeanwhileEnds() = runTest {
        val repository = repository { offset ->
            PagedResponse(if (offset == 0) List(100, ::coach) else emptyList(), total = 500)
        }

        assertEquals(100, repository.getRankedCoaches(null).size)
        assertEquals(2, requests.size)
    }
}
