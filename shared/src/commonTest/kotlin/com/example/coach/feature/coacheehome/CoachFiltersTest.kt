package com.example.coach.feature.coacheehome

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.PartOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoachFiltersTest {

    /**
     * Three coaches with deliberately varied ratings, prices, experience, delivery modes,
     * audiences, and batch types so every sort + filter dimension can be exercised.
     *
     * a: music, REMOTE,    ₹500,  3 yrs, rating 4.5, ADULTS,      ONE_ON_ONE
     * b: fitness, IN_PERSON, ₹200, 8 yrs, unrated,   KIDS,        GROUP
     * c: music+dance, BOTH, ₹1000, 5 yrs, rating 4.8, ADULTS+KIDS, ONLINE+GROUP
     */
    private val coaches = listOf(
        Coach(
            id = "a", name = "Alice",
            categoryIds = listOf("music"),
            deliveryMode = DeliveryMode.REMOTE,
            pricePerSession = 500,
            experienceYears = 3,
            bio = "",
            rating = 4.5, ratingCount = 10,
            audienceTypes = listOf(AudienceType.ADULTS),
            batchTypes = listOf(BatchType.ONE_ON_ONE)
        ),
        Coach(
            id = "b", name = "Bob",
            categoryIds = listOf("fitness"),
            deliveryMode = DeliveryMode.IN_PERSON,
            pricePerSession = 200,
            experienceYears = 8,
            bio = "",
            rating = null, ratingCount = 0,
            audienceTypes = listOf(AudienceType.KIDS),
            batchTypes = listOf(BatchType.GROUP)
        ),
        Coach(
            id = "c", name = "Carol",
            categoryIds = listOf("music", "dance"),
            deliveryMode = DeliveryMode.BOTH,
            pricePerSession = 1000,
            experienceYears = 5,
            bio = "",
            rating = 4.8, ratingCount = 20,
            audienceTypes = listOf(AudienceType.ADULTS, AudienceType.KIDS),
            batchTypes = listOf(BatchType.ONLINE, BatchType.GROUP)
        )
    )

    @Test
    fun sortByRecommendedKeepsTheRankedOrderItWasGiven() {
        // The caller passes coaches already ranked by CoachRankingScorer; b has no rating
        // but must stay ahead of c.
        val ranked = listOf(coaches[1], coaches[2], coaches[0])
        val result = ranked.applyFilters(CoachFilters(sort = SortOption.RECOMMENDED))
        assertEquals(listOf("b", "c", "a"), result.map { it.id })
    }

    @Test
    fun sortBySoonestFreePutsCoachesWithoutAFreeTimeLast() {
        val soonest = CoachFilters().toggleSoonestFree()

        assertEquals(listOf("c", "b", "a"), coaches.applyFilters(soonest, mapOf("b" to NextFree(2), "c" to NextFree(1))).map { it.id })
        assertEquals(coaches, coaches.applyFilters(soonest))
        assertEquals(CoachFilters(), soonest.toggleSoonestFree())
    }

    @Test
    fun onlyCoachesWhoAreFreeWhenTheLearnerIsStay() {
        val evenings = CoachFilters(freeAt = setOf(PartOfWeek.WEEKDAY_EVENING, PartOfWeek.WEEKEND_EVENING))
        val nextFree = mapOf(
            "a" to NextFree(1, setOf(PartOfWeek.WEEKDAY_MORNING)),
            "b" to NextFree(2, setOf(PartOfWeek.WEEKDAY_MORNING, PartOfWeek.WEEKEND_EVENING))
        )
        assertEquals(listOf("b"), coaches.applyFilters(evenings, nextFree).map { it.id })
        assertEquals(1, evenings.activeCount)

        // Not loaded, or from a backend that doesn't say.
        assertEquals(coaches, coaches.applyFilters(evenings))
        assertEquals(coaches, coaches.applyFilters(evenings, mapOf("a" to NextFree(1))))
    }

    @Test
    fun sortByRatingDescNullsLast() {
        val result = coaches.applyFilters(CoachFilters(sort = SortOption.RATING))
        assertEquals("c", result.first().id)
        assertEquals("b", result.last().id)
    }

    @Test
    fun sortByPriceLowToHigh() {
        // b(₹200) < a(₹500) < c(₹1000)
        val result = coaches.applyFilters(CoachFilters(sort = SortOption.PRICE_LOW_TO_HIGH))
        assertEquals(listOf("b", "a", "c"), result.map { it.id })
    }

    @Test
    fun sortByExperienceDesc() {
        // b(8) > c(5) > a(3)
        val result = coaches.applyFilters(CoachFilters(sort = SortOption.EXPERIENCE))
        assertEquals(listOf("b", "c", "a"), result.map { it.id })
    }

    @Test
    fun filterByDeliveryModeRemoteMatchesBoth() {
        // REMOTE filter: a(REMOTE) passes; c(BOTH) passes; b(IN_PERSON) fails
        val result = coaches.applyFilters(CoachFilters(deliveryModes = setOf(DeliveryMode.REMOTE)))
        assertEquals(2, result.size)
        assertTrue(result.any { it.id == "a" })
        assertTrue(result.any { it.id == "c" })
    }

    @Test
    fun filterByDeliveryModeInPersonMatchesBoth() {
        // IN_PERSON filter: b(IN_PERSON) passes; c(BOTH) passes; a(REMOTE) fails
        val result = coaches.applyFilters(CoachFilters(deliveryModes = setOf(DeliveryMode.IN_PERSON)))
        assertEquals(2, result.size)
        assertTrue(result.any { it.id == "b" })
        assertTrue(result.any { it.id == "c" })
    }

    @Test
    fun combinedCategoryAndBatchFilter() {
        // music + ONE_ON_ONE: a passes both; c has music but no ONE_ON_ONE; b has neither
        val result = coaches.applyFilters(
            CoachFilters(
                categoryIds = setOf("music"),
                batchTypes = setOf(BatchType.ONE_ON_ONE)
            )
        )
        assertEquals(listOf("a"), result.map { it.id })
    }

    @Test
    fun emptyFiltersReturnsEveryCoachInTheSameOrder() {
        assertEquals(coaches, coaches.applyFilters(CoachFilters()))
    }

    @Test
    fun activeCountZeroForDefaultFilters() {
        assertEquals(0, CoachFilters().activeCount)
    }

    @Test
    fun activeCountIncrementsPerDimension() {
        val f = CoachFilters(
            categoryIds = setOf("music"),
            sort = SortOption.RATING
        )
        assertEquals(2, f.activeCount)
    }
}
