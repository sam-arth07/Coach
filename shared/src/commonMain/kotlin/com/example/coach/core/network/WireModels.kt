package com.example.coach.core.network

import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.NextFree
import com.example.coach.core.model.PartOfWeek
import com.example.coach.core.model.Review
import com.example.coach.core.session.UserRole
import kotlinx.serialization.Serializable

/**
 * Request/response shapes that don't correspond 1:1 to a domain model —
 * either write-only fields the backend doesn't echo back (e.g. [CreateInterestRequestBody.coachName]),
 * or server-generated response wrappers. See docs/backend-integration-handoff.md "Endpoint reference".
 */

@Serializable
data class MeResponse(val id: String = "", val roles: List<UserRole> = emptyList())

/** The one field of either profile that says whether onboarding was finished. */
@Serializable
data class ProfilePhotoResponse(val photoRef: String? = null)

@Serializable
data class SetRoleRequest(val role: UserRole)

@Serializable
data class RegisterPushDeviceRequest(val deviceId: String)

@Serializable
data class CreateInterestRequestBody(
    val coachId: String,
    val coachName: String,
    val serviceName: String,
    val message: String,
    val consentGiven: Boolean,
    val requestId: String
)

@Serializable
data class SubmitReviewRequestBody(
    val coacheeName: String,
    val rating: Int,
    val comment: String
)

/** The rating and comment are those the coach read, so that the answer isn't put under a changed review. */
@Serializable
data class ReviewReplyRequestBody(val reply: String, val rating: Int, val comment: String)

/** The caller's own review of a coach, null when they have not left one. */
@Serializable
data class MyReviewResponse(val review: Review? = null)

@Serializable
data class CreateThreadRequestBody(
    val coachId: String,
    val coachName: String,
    val coacheeName: String,
    val firstMessage: String
)

@Serializable
data class SendMessageRequestBody(val text: String, val requestId: String)

@Serializable
data class SendPhotoRequestBody(val photoRef: String, val requestId: String)

@Serializable
data class SuggestTimeRequestBody(val suggestedStartsAtEpochMs: Long, val requestId: String)

@Serializable
data class TakeBackTimeRequestBody(val withdrawnStartsAtEpochMs: Long, val requestId: String)

@Serializable
data class TimeClosedRequestBody(val closed: Boolean)

@Serializable
data class FreeTimeAlertBody(val on: Boolean)

@Serializable
data class PaidRequestBody(val paid: Boolean)

@Serializable
data class DayOffRequestBody(val reason: String)

@Serializable
data class DayOffResponse(val cancelledSessions: Int)

@Serializable
data class NoteRequestBody(val note: String)

@Serializable
data class SummaryRequestBody(val summary: String)

@Serializable
data class PresignRequestBody(val contentType: String)

@Serializable
data class PresignResponse(val uploadUrl: String, val ref: String)

@Serializable
data class NextFreeResponse(
    val coachId: String,
    val startsAtEpochMs: Long,
    /** Names of [PartOfWeek]. */
    val freeAt: List<String> = emptyList()
) {
    fun toNextFree() = NextFree(startsAtEpochMs, PartOfWeek.entries.filterTo(mutableSetOf()) { it.name in freeAt })
}

@Serializable
data class CreateBookingRequestBody(
    val coachId: String,
    val startsAtEpochMs: Long,
    /** Later weeks at the same time, booked along with it or not at all. */
    val laterStartsAtEpochMs: List<Long>,
    val deliveryMode: DeliveryMode,
    val note: String,
    val requestId: String
)

@Serializable
data class MoveBookingRequestBody(val startsAtEpochMs: Long)

@Serializable
data class AddTaskRequestBody(val text: String, val requestId: String)

@Serializable
data class TaskDoneRequestBody(val done: Boolean)

@Serializable
data class SaveNoteRequestBody(val text: String)

/** @param was The number the coach saw, so that a session booked meanwhile isn't overlooked. */
@Serializable
data class PrepaidSessionsRequestBody(val sessions: Int, val was: Int)

@Serializable
data class CancelBookingRequestBody(val reason: String)
