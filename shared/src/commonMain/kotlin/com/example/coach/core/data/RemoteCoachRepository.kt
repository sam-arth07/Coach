package com.example.coach.core.data

import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

/** Client requests one large page (max the backend allows) rather than threading real pagination through the UI — see handoff doc "Pagination". */
private const val MAX_PAGE_SIZE = 100

class RemoteCoachRepository(private val client: HttpClient) : CoachRepository {

    override suspend fun getCategories(): List<Category> =
        client.get("/categories").bodyOrThrow()

    override suspend fun getAllCoaches(): List<Coach> =
        client.get("/coaches") { parameter("limit", MAX_PAGE_SIZE) }
            .bodyOrThrow<PagedResponse<Coach>>().items

    override suspend fun getFeaturedCoaches(): List<Coach> =
        client.get("/coaches/featured").bodyOrThrow()

    override suspend fun getCoachesByCategory(categoryId: String): List<Coach> =
        client.get("/coaches") {
            parameter("categoryId", categoryId)
            parameter("limit", MAX_PAGE_SIZE)
        }.bodyOrThrow<PagedResponse<Coach>>().items

    override suspend fun getRankedCoaches(categoryId: String?): List<Coach> =
        client.get("/coaches/ranked") {
            categoryId?.let { parameter("categoryId", it) }
            parameter("limit", MAX_PAGE_SIZE)
        }.bodyOrThrow<PagedResponse<Coach>>().items

    override suspend fun getCoachById(id: String): Coach? {
        val response = client.get("/coaches/$id")
        if (response.status == HttpStatusCode.NotFound) return null
        return response.bodyOrThrow()
    }

    override suspend fun searchCoaches(query: String): List<Coach> =
        client.get("/coaches/search") {
            parameter("q", query)
            parameter("limit", MAX_PAGE_SIZE)
        }.bodyOrThrow<PagedResponse<Coach>>().items
}
