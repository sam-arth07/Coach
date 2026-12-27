package com.example.coach.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes : NavKey {
    /** Shown while the saved session is restored; see SessionState.startStack. */
    @Serializable
    data object Splash : Routes

    @Serializable
    data object Landing : Routes

    @Serializable
    data object Welcome : Routes

    @Serializable
    data object MobileVerification : Routes

    @Serializable
    data class VerifyOtp(val phoneNumber: String) : Routes

    @Serializable
    data object YourName : Routes

    @Serializable
    data object SelfieCapture : Routes

    @Serializable
    data object CoachReady : Routes

    @Serializable
    data object CoacheeHome : Routes

    @Serializable
    data object CoachHome : Routes

    @Serializable
    data object CoachProfile : Routes

    @Serializable
    data object CoacheeProfile : Routes

    @Serializable
    data object DeleteAccount : Routes

    // null categoryId means "browse all" (explore entry point)
    @Serializable
    data class CoachList(val categoryId: String? = null) : Routes

    @Serializable
    data class CoachDetail(val coachId: String) : Routes

    @Serializable
    data class SendInterest(val coachId: String, val draft: String = "") : Routes

    /**
     * With a [threadId] its chat opens too, with [rate] the rating dialog on top, and [draft] ready to send.
     * A [rating] above 0 is picked in the dialog already.
     */
    @Serializable
    data class Queries(
        val threadId: String? = null,
        val rate: Boolean = false,
        val draft: String = "",
        val rating: Int = 0
    ) : Routes

    @Serializable
    data class BookSession(
        val coachId: String,
        /** The free time that was already picked on the coach's page. */
        val startsAtEpochMs: Long? = null
    ) : Routes

    @Serializable
    data object Sessions : Routes

    @Serializable
    data class SessionDetail(val bookingId: String) : Routes

    /** Another time for a session the signed-in learner booked. */
    @Serializable
    data class MoveSession(val bookingId: String) : Routes

    /** The signed-in coach writes for the learner what a session was about. */
    @Serializable
    data class SessionSummary(val bookingId: String) : Routes

    /** The signed-in coach proposes a session to the learner of a conversation. */
    @Serializable
    data class SuggestTime(val threadId: String, val coachId: String, val name: String) : Routes

    /** Everyone the signed-in coach teaches. */
    @Serializable
    data object Learners : Routes

    /** The signed-in coach's notes about the learner of a conversation. */
    @Serializable
    data class Learner(val threadId: String, val name: String, val accountDeleted: Boolean = false) : Routes

    /** What the learner of a conversation has to do between sessions. For both sides. */
    @Serializable
    data class Practice(val threadId: String) : Routes

    /** When the signed-in coach can be booked. With [atPlace], it opens at where the sessions are. */
    @Serializable
    data class SessionHours(val atPlace: Boolean = false) : Routes

    /** Single times of the signed-in coach, to close and open. */
    @Serializable
    data object SessionTimes : Routes

    /** What learners wrote about the signed-in coach. */
    @Serializable
    data object MyReviews : Routes

    // With a section, the form goes through what is open one step at a time, starting there.
    // It is ProfileSection.name; kept as String so the route stays @Serializable-simple
    @Serializable
    data class EditCoachProfile(val section: String? = null) : Routes

    @Serializable
    data object ComponentGallery : Routes
}
