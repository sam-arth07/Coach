package com.example.coach.core.model

import kotlinx.serialization.Serializable

/**
 * A conversation between a coachee and a coach, started by a coachee's
 * interest request. Denormalized names/preview keep the inbox list cheap
 * to render without loading every message.
 */
@Serializable
data class QueryThread(
    val id: String,
    val coachId: String,
    val coachName: String,
    val coacheeName: String,
    val lastMessagePreview: String,
    val lastMessageAtEpochMs: Long,
    val unread: Boolean = false,
    /** The other person deleted their account, so the chat can only be read. */
    val accountDeleted: Boolean = false,
    /** When the newest message was sent, if the other person has seen them all. */
    val seenUntilEpochMs: Long? = null,
    /** What the other person looks like, null without a photo. */
    val photoRef: String? = null
)

/** Who the conversation is with, for the coach or for the learner. */
fun QueryThread.otherName(isCoachView: Boolean): String = if (isCoachView) coacheeName else coachName

/** Whether the name of the other person contains [namePart]. */
fun QueryThread.isWith(namePart: String, isCoachView: Boolean): Boolean =
    otherName(isCoachView).contains(namePart, ignoreCase = true)

@Serializable
data class QueryMessage(
    val id: String,
    val threadId: String,
    val senderIsCoach: Boolean,
    val text: String,
    val sentAtEpochMs: Long,
    /** Set on a photo. Then [text] only says that it is one. */
    val photoRef: String? = null,
    /** Set when the coach suggests a session at that time. [text] says the same, in the coach's time zone. */
    val suggestedStartsAtEpochMs: Long? = null,
    /** Set when the coach takes back what they suggested before for that time. [text] says so too. */
    val withdrawnStartsAtEpochMs: Long? = null
)
