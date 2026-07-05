package com.example.coach.core.data

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import kotlinx.coroutines.flow.StateFlow

/**
 * Message threads between coachees and coaches. Backed by
 * [MockQueriesRepository] until a real API exists; keep call shapes
 * suspend-based so the swap is transparent.
 */
interface QueriesRepository {
    /**
     * Live thread list for one perspective. In the mock there is a single
     * pretend signed-in user on each side, so [asCoach] just picks which
     * seeded subset is visible.
     */
    fun threads(asCoach: Boolean): StateFlow<List<QueryThread>>
    suspend fun getMessages(threadId: String): List<QueryMessage>
    suspend fun sendMessage(threadId: String, text: String, senderIsCoach: Boolean): QueryMessage
    /**
     * Idempotent per (coachId, coacheeName): if a thread between the pair
     * already exists, [firstMessage] is appended to it and the existing
     * thread is returned — repeated interests must never fork a new thread.
     */
    suspend fun createThread(
        coachId: String,
        coachName: String,
        coacheeName: String,
        firstMessage: String
    ): QueryThread
}
