package com.example.coach.core.model

enum class AudienceType {
    ADULTS,
    KIDS
}

enum class BatchType {
    ONE_ON_ONE,
    GROUP,
    ONLINE
}

/**
 * A named offering with both per-session and monthly pricing, e.g.
 * "Yoga for beginners @499/hr (9000 monthly)". [note] carries optional
 * expectation-setting copy shown under the package list.
 */
data class SessionPackage(
    val name: String,
    val hourlyPrice: Int,
    val monthlyPrice: Int,
    val note: String? = null
)
