package com.example.coach.core.data

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import kotlinx.coroutines.flow.Flow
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

    /**
     * The conversation, oldest first, and again each time a message is added
     * by either side, for as long as it is collected. Collecting it is
     * "opening" the thread: it clears the thread's unread marker.
     *
     * Fails if the conversation can't be loaded. Once it has been, a lost
     * connection only delays new messages.
     */
    fun messages(threadId: String): Flow<List<QueryMessage>>

    /**
     * Read-only: unlike [messages] (which clears the thread's unread
     * marker as a side effect of "opening" it), this does not mutate state.
     * For scans that only need to check reply status without simulating the
     * coach actually opening every thread — e.g. a reply-rate stat.
     */
    suspend fun hasCoachReplied(threadId: String): Boolean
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
