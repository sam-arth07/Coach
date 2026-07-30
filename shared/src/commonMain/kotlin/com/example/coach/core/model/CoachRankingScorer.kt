package com.example.coach.core.model

/**
 * Pure discovery-ranking function. Boost-ready: [boostMultiplier] is reserved
 * for the future premium-placement tier (Phase 3) and defaults to 0 — no
 * monetization UI exists yet. See docs/prd-coach-visibility.md §8.
 *
 * Runs client-side against mock data today; the exact same function moves
 * server-side once a real API exists (Phase 4) — keep it a pure function of
 * [Coach] so that move stays mechanical.
 */
object CoachRankingScorer {

    private const val W_COMPLETENESS = 0.30
    private const val W_RESPONSIVENESS = 0.25
    private const val W_RATING = 0.30
    private const val W_VERIFICATION = 0.15

    // Cold start: coaches with too few reviews to trust the raw average get a
    // floor score instead of being buried behind review-heavy coaches.
    private const val COLD_START_REVIEW_FLOOR = 3
    private const val COLD_START_RATING_FLOOR = 3.5

    fun score(coach: Coach, boostMultiplier: Double = 0.0): Double =
        W_COMPLETENESS * completenessScore(coach) +
            W_RESPONSIVENESS * responsivenessScore(coach) +
            W_RATING * ratingScore(coach) +
            W_VERIFICATION * verificationScore(coach) +
            boostMultiplier

    private fun completenessScore(coach: Coach): Double {
        val signals = listOf(
            coach.photoGallery.isNotEmpty(),
            coach.bio.isNotBlank(),
            coach.packages.isNotEmpty(),
            coach.certifications.isNotEmpty(),
            coach.sessionDays.isNotEmpty()
        )
        return signals.count { it }.toDouble() / signals.size
    }

    private fun responsivenessScore(coach: Coach): Double =
        if (coach.responsiveTier == ResponsiveTier.RESPONSIVE) 1.0 else 0.5

    private fun ratingScore(coach: Coach): Double {
        val rating = coach.rating
        if (rating == null || coach.ratingCount < COLD_START_REVIEW_FLOOR) {
            return COLD_START_RATING_FLOOR / 5.0
        }
        return rating / 5.0
    }

    private fun verificationScore(coach: Coach): Double =
        if (coach.verificationStatus == VerificationStatus.VERIFIED) 1.0 else 0.0
}
