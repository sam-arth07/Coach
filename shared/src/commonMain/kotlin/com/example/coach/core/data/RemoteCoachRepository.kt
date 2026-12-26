package com.example.coach.core.data

import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

/** The largest page the backend sends. */
private const val MAX_PAGE_SIZE = 100

class RemoteCoachRepository(private val client: HttpClient) : CoachRepository {

    override suspend fun getCategories(): List<Category> =
        client.get("/categories").bodyOrThrow()

    override suspend fun getAllCoaches(): List<Coach> =
        allPages("/coaches")

    override suspend fun getFeaturedCoaches(): List<Coach> =
        client.get("/coaches/featured").bodyOrThrow()

    override suspend fun getCoachesByCategory(categoryId: String): List<Coach> =
        allPages("/coaches", "categoryId" to categoryId)

    override suspend fun getRankedCoaches(categoryId: String?): List<Coach> =
        allPages("/coaches/ranked", "categoryId" to categoryId)

    override suspend fun getCoachById(id: String): Coach? {
        val response = client.get("/coaches/$id")
        if (response.status == HttpStatusCode.NotFound) return null
        return response.bodyOrThrow()
    }

    override suspend fun searchCoaches(query: String): List<Coach> =
        allPages("/coaches/search", "q" to query)

    /**
     * Every coach, because filtering and sorting happen on the phone and would miss the ones on a
     * page that wasn't loaded. The order can change between two pages, so a coach may come twice.
     */
    private suspend fun allPages(path: String, filter: Pair<String, String?>? = null): List<Coach> {
        val coaches = LinkedHashMap<String, Coach>()
        var offset = 0
        do {
            val page = client.get(path) {
                filter?.let { (name, value) -> parameter(name, value) }
                parameter("limit", MAX_PAGE_SIZE)
                parameter("offset", offset)
            }.bodyOrThrow<PagedResponse<Coach>>()
            page.items.forEach { coaches.getOrPut(it.id) { it } }
            offset += MAX_PAGE_SIZE
        } while (offset < page.total && page.items.isNotEmpty())
        return coaches.values.toList()
    }
}
