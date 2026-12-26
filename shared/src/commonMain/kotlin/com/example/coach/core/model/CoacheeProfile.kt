package com.example.coach.core.model

import kotlinx.serialization.Serializable

/**
 * The signed-in coachee's own profile. Sparse by design — coachees are
 * consumers; identity basics are all discovery needs from them.
 */
@Serializable
data class CoacheeProfile(
    val name: String = "",
    val photoRef: String? = null,
    val location: String = "",
    /** What they want to achieve. The coaches they have a chat with can read it. */
    val goal: String = ""
)

const val MAX_GOAL_LENGTH = 300
