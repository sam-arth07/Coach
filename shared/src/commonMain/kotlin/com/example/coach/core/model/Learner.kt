package com.example.coach.core.model

import kotlinx.serialization.Serializable

/** One learner, as the signed-in coach sees them. */
@Serializable
data class Learner(
    val sessionsDone: Int = 0,
    /** Null before their first session together. */
    val lastSessionAtEpochMs: Long? = null,
    /** What the coach wrote down, for themselves only. */
    val note: String = ""
)
