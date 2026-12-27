package com.example.coach.feature.coacheehome

import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.PartOfWeek

/** What the sheet with the filters can show. */
enum class FilterSection(val label: String) {
    SORT_BY("Sort By"),
    CATEGORY("Category"),
    WHEN("When"),
    DELIVERY("Delivery"),
    AUDIENCE("Audience"),
    BATCH("Batch")
}

enum class SortOption {
    RECOMMENDED,
    SOONEST_FREE,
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
    /** When the learner has time. */
    val freeAt: Set<PartOfWeek> = emptySet(),
    val sort: SortOption = SortOption.RECOMMENDED
) {
    val activeCount: Int
        get() = listOf(
            categoryIds.isNotEmpty(),
            deliveryModes.isNotEmpty(),
            audienceTypes.isNotEmpty(),
            batchTypes.isNotEmpty(),
            freeAt.isNotEmpty(),
            sort != SortOption.RECOMMENDED
        ).count { it }

    /** Sorted by who is free first, or as recommended again if it already was. */
    fun toggleSoonestFree(): CoachFilters =
        copy(sort = if (sort == SortOption.SOONEST_FREE) SortOption.RECOMMENDED else SortOption.SOONEST_FREE)
}

/**
 * Pure filter + sort pipeline. Each non-empty dimension acts as an AND gate;
 * within a dimension options are OR-ed.
 *
 * Delivery semantics: a coach whose [Coach.deliveryMode] is [DeliveryMode.BOTH]
 * satisfies both the REMOTE and IN_PERSON filter options.
 *
 * [nextFree] is when each coach can be booked, by their id. Coaches who aren't in it come last when sorting by it.
 * While it says nothing about the parts of the week, filtering by those leaves everyone in.
 */
fun List<Coach>.applyFilters(filters: CoachFilters, nextFree: Map<String, NextFree> = emptyMap()): List<Coach> {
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

    if (filters.freeAt.isNotEmpty() && nextFree.values.any { it.freeAt.isNotEmpty() }) {
        result = result.filter { coach -> nextFree[coach.id]?.freeAt.orEmpty().any { it in filters.freeAt } }
    }

    return result.sortedFor(filters.sort, nextFree)
}

private fun List<Coach>.sortedFor(sort: SortOption, nextFree: Map<String, NextFree>): List<Coach> =
    when (sort) {
        // "Recommended" means "trust the caller's ordering" — for discovery
        // surfaces that's CoachRankingScorer's ranked order (CoachRepository.
        // getRankedCoaches). Re-sorting by rating/experience here would silently
        // discard that ranking, so RECOMMENDED is a no-op sort.
        SortOption.RECOMMENDED -> this
        SortOption.SOONEST_FREE -> sortedBy { nextFree[it.id]?.startsAtEpochMs ?: Long.MAX_VALUE }
        SortOption.RATING -> sortedWith(
            compareByDescending { it.rating ?: Double.NEGATIVE_INFINITY }
        )
        SortOption.PRICE_LOW_TO_HIGH -> sortedBy { it.pricePerSession }
        SortOption.EXPERIENCE -> sortedByDescending { it.experienceYears }
    }

/** A place where [coachCount] coaches teach in person. */
data class CoachLocation(val name: String, val coachCount: Int)

/**
 * The places these coaches teach in person, busiest first. Coaches type their
 * own location, so spellings that differ only in case or spaces count as one.
 */
fun List<Coach>.inPersonLocations(): List<CoachLocation> =
    filter { it.deliveryMode != DeliveryMode.REMOTE && it.location.isNotBlank() }
        .groupBy { it.location.trim().lowercase() }
        .map { (_, coaches) -> CoachLocation(coaches.first().location.trim(), coaches.size) }
        .sortedWith(compareByDescending<CoachLocation> { it.coachCount }.thenBy { it.name })

/** Coaches who teach at [location] or online, which works from everywhere. Null means anywhere. */
fun List<Coach>.reachableFrom(location: String?): List<Coach> = if (location == null) {
    this
} else {
    filter { it.deliveryMode != DeliveryMode.IN_PERSON || it.location.trim().equals(location, ignoreCase = true) }
}
