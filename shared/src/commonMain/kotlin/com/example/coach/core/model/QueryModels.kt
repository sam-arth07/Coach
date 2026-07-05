package com.example.coach.core.model

/**
 * A conversation between a coachee and a coach, started by a coachee's
 * interest request. Denormalized names/preview keep the inbox list cheap
 * to render without loading every message.
 */
data class QueryThread(
    val id: String,
    val coachId: String,
    val coachName: String,
    val coacheeName: String,
    val lastMessagePreview: String,
    val lastMessageAtEpochMs: Long,
    val unread: Boolean = false
)

data class QueryMessage(
    val id: String,
    val threadId: String,
    val senderIsCoach: Boolean,
    val text: String,
    val sentAtEpochMs: Long
)
