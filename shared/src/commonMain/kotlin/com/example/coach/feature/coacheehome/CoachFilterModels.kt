package com.example.coach.feature.coacheehome

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode

enum class SortOption {
    RECOMMENDED,
    PRICE_LOW_TO_HIGH,
    EXPERIENCE,
    RATING
}

/**
 * Immutable filter + sort state for the coach discovery grid.
 *
 * [activeCount] counts how many dimensions have a non-default selection so
 * the "Filter & Sort" chip can show a suffix badge.
 */
data class CoachFilters(
    val categoryIds: Set<String> = emptySet(),
    val deliveryModes: Set<DeliveryMode> = emptySet(),
    val audienceTypes: Set<AudienceType> = emptySet(),
    val batchTypes: Set<BatchType> = emptySet(),
    val sort: SortOption = SortOption.RECOMMENDED
) {
    val activeCount: Int
        get() = listOf(
            categoryIds.isNotEmpty(),
            deliveryModes.isNotEmpty(),
            audienceTypes.isNotEmpty(),
            batchTypes.isNotEmpty(),
            sort != SortOption.RECOMMENDED
        ).count { it }
}

/**
 * Pure filter + sort pipeline. Each non-empty dimension acts as an AND gate;
 * within a dimension options are OR-ed.
 *
 * Delivery semantics: a coach whose [Coach.deliveryMode] is [DeliveryMode.BOTH]
 * satisfies both the REMOTE and IN_PERSON filter options.
 */
fun List<Coach>.applyFilters(filters: CoachFilters): List<Coach> {
    var result = this

    if (filters.categoryIds.isNotEmpty()) {
        result = result.filter { coach ->
            coach.categoryIds.any { it in filters.categoryIds }
        }
    }

    if (filters.deliveryModes.isNotEmpty()) {
        result = result.filter { coach ->
            filters.deliveryModes.any { filterMode ->
                when (filterMode) {
                    DeliveryMode.REMOTE ->
                        coach.deliveryMode == DeliveryMode.REMOTE ||
                            coach.deliveryMode == DeliveryMode.BOTH
                    DeliveryMode.IN_PERSON ->
                        coach.deliveryMode == DeliveryMode.IN_PERSON ||
                            coach.deliveryMode == DeliveryMode.BOTH
                    DeliveryMode.BOTH -> true
                }
            }
        }
    }

    if (filters.audienceTypes.isNotEmpty()) {
        result = result.filter { coach ->
            coach.audienceTypes.any { it in filters.audienceTypes }
        }
    }

    if (filters.batchTypes.isNotEmpty()) {
        result = result.filter { coach ->
            coach.batchTypes.any { it in filters.batchTypes }
        }
    }

    return when (filters.sort) {
        // "Recommended" means "trust the caller's ordering" — for discovery
        // surfaces that's CoachRankingScorer's ranked order (CoachRepository.
        // getRankedCoaches). Re-sorting by rating/experience here would silently
        // discard that ranking, so RECOMMENDED is a no-op sort.
        SortOption.RECOMMENDED -> result
        SortOption.RATING -> result.sortedWith(
            compareByDescending { it.rating ?: Double.NEGATIVE_INFINITY }
        )
        SortOption.PRICE_LOW_TO_HIGH -> result.sortedBy { it.pricePerSession }
        SortOption.EXPERIENCE -> result.sortedByDescending { it.experienceYears }
    }
}
