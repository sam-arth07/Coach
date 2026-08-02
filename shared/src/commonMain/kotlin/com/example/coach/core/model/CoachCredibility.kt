package com.example.coach.core.model

import kotlinx.serialization.Serializable

/**
 * Manually/admin-set for now (Phase 1 of docs/prd-coach-visibility.md) — a
 * real KYC pipeline replacing this is Phase 4, backend-dependent.
 */
@Serializable
enum class VerificationStatus {
    NONE,
    PENDING,
    VERIFIED
}

/**
 * Coarse, periodically recomputed tier (Airbnb Superhost / Etsy Star Seller
 * pattern) — deliberately not a live response-time-in-minutes ticker. See
 * docs/prd-coach-visibility.md §3/§6 for why.
 */
@Serializable
enum class ResponsiveTier {
    STANDARD,
    RESPONSIVE
}

@Serializable
data class Certification(
    val name: String,
    val issuer: String,
    val proofRef: String? = null
)
