package com.example.coach.core.network

import kotlinx.serialization.Serializable

/** Envelope every paginated list endpoint returns — see handoff doc "Pagination". */
@Serializable
data class PagedResponse<T>(
    val items: List<T>,
    val total: Int
)
