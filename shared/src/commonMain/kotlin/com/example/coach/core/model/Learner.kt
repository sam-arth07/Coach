package com.example.coach.core.model

import kotlinx.serialization.Serializable

/** One learner, as the signed-in coach sees them. */
@Serializable
data class Learner(
    val sessionsDone: Int = 0,
    /** Null before their first session together. */
    val lastSessionAtEpochMs: Long? = null,
    /** What the coach wrote down, for themselves only. */
    val note: String = "",
    /** What the learner wants to achieve, from their profile. */
    val goal: String = "",
    /** What they have left to practise, and what they did of it since the last session. */
    val tasksToDo: Int = 0,
    val tasksDone: Int = 0,
    /** Paid for and not booked yet, by the coach's own count. */
    val prepaidSessions: Int = 0
)

/** One learner in the list of all of the signed-in coach's. */
@Serializable
data class ListedLearner(
    val threadId: String,
    val name: String,
    val photoRef: String? = null,
    val accountDeleted: Boolean = false,
    val sessionsDone: Int = 0,
    /** Those that took place and weren't noted as paid. */
    val unpaidSessions: Int = 0,
    val lastSessionAtEpochMs: Long? = null,
    /** May have started already. Null if nothing is booked. */
    val nextSessionAtEpochMs: Long? = null,
    /** What the coach wrote down, for themselves only. */
    val note: String = "",
    /** What the learner wants to achieve, from their profile. */
    val goal: String = "",
    /** What they have left to practise, and what they did of it since the last session. */
    val tasksToDo: Int = 0,
    val tasksDone: Int = 0,
    /** Paid for and not booked yet, by the coach's own count. */
    val prepaidSessions: Int = 0
)
