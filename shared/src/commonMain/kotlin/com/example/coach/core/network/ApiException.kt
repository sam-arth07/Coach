package com.example.coach.core.network

import kotlinx.serialization.Serializable

/** Wire shape of every non-2xx response — see backend-integration-handoff.md "Error contract". */
@Serializable
data class ApiErrorBody(val code: String, val message: String)

/**
 * Thrown by every Remote*Repository call on a non-2xx response or transport
 * failure. [message] is already human-readable copy (backend's, or a generic
 * fallback), safe to show directly in a snackbar.
 */
class ApiException(
    override val message: String,
    val code: String? = null,
    val httpStatus: Int? = null
) : Exception(message) {
    /** Session missing/expired — needs re-auth, not just an error toast. */
    val isUnauthorized: Boolean get() = httpStatus == 401
    val isForbidden: Boolean get() = httpStatus == 403
    val isNotFound: Boolean get() = httpStatus == 404

    /** The account is gone: with a 401 the caller's own, otherwise the other person's. */
    val isAccountDeleted: Boolean get() = code == "ACCOUNT_DELETED"

    /** The coach paused new coachees, so a conversation with them can't be started. */
    val isCoachNotAccepting: Boolean get() = code == "COACH_NOT_ACCEPTING"

    /** The learner saved as many coaches as they can. */
    val isSavedListFull: Boolean get() = code == "SAVED_COACHES_FULL"

    /** Someone else booked this time first, or it is too soon by now. */
    val isTimeTaken: Boolean get() = code == "SLOT_TAKEN"

    /** The coach can't take back a time that was booked or taken back already. */
    val isNotSuggested: Boolean get() = code == "NOT_SUGGESTED"

    /** The time itself is free, but one of the later weeks to book with it isn't. */
    val isLaterTimeTaken: Boolean get() = code == "LATER_SLOT_TAKEN"

    /** The session has started, or was cancelled or moved from another device. */
    val isSessionChanged: Boolean get() = code == "SESSION_CHANGED"

    /** A session was booked or cancelled since the coach saw the number of prepaid ones. */
    val isPrepaidChanged: Boolean get() = code == "PREPAID_CHANGED"

    /** The learner changed the review while the coach was answering it. */
    val isReviewChanged: Boolean get() = code == "REVIEW_CHANGED"
}
