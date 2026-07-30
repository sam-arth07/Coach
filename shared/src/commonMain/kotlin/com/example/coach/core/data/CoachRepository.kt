package com.example.coach.core.data

import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach

/**
 * Read side of the coach marketplace. Backed by [MockCoachRepository] until a
 * real API exists; keep call shapes suspend-based so the swap is transparent.
 */
interface CoachRepository {
    suspend fun getCategories(): List<Category>
    suspend fun getAllCoaches(): List<Coach>
    suspend fun getFeaturedCoaches(): List<Coach>
    suspend fun getCoachesByCategory(categoryId: String): List<Coach>

    /**
     * Same category-filtering semantics as [getCoachesByCategory]/[getAllCoaches]
     * (null categoryId = all coaches), sorted descending by
     * [com.example.coach.core.model.CoachRankingScorer]. Discovery surfaces
     * should call this instead of the unranked getters above.
     */
    suspend fun getRankedCoaches(categoryId: String?): List<Coach>

    suspend fun getCoachById(id: String): Coach?
    suspend fun searchCoaches(query: String): List<Coach>
}
