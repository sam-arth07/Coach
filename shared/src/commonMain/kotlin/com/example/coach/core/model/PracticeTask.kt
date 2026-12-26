package com.example.coach.core.model

import kotlinx.serialization.Serializable

/** Something a coach gave a learner to do between sessions, as both of them see it. */
@Serializable
data class PracticeTask(
    val id: String,
    val threadId: String,
    val text: String,
    /** Null until the learner ticks it off. */
    val doneAtEpochMs: Long? = null
) {
    val isDone: Boolean get() = doneAtEpochMs != null
}

/** One that the signed-in learner still has to do, from any of their coaches. */
@Serializable
data class OwnPracticeTask(
    val id: String,
    val threadId: String,
    val text: String,
    val coachName: String = ""
)
