package com.example.coach.core.model

/**
 * The signed-in coachee's own profile. Sparse by design — coachees are
 * consumers; identity basics are all discovery needs from them.
 */
data class CoacheeProfile(
    val name: String = "",
    val photoRef: String? = null,
    val location: String = ""
)
