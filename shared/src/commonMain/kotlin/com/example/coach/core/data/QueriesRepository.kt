package com.example.coach.core.data

import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The most conversations an inbox holds. Older ones are found with [QueriesRepository.search]. */
const val INBOX_SIZE = 100

/**
 * Message threads between coachees and coaches. Backed by
 * [MockQueriesRepository] until a real API exists; keep call shapes
 * suspend-based so the swap is transparent.
 */
interface QueriesRepository {
    /**
     * Live inbox for one perspective, the newest [INBOX_SIZE] conversations, newest first. Empty for
     * someone who isn't signed in in that role. In the mock there is a single
     * pretend signed-in user on each side, so [asCoach] just picks which
     * seeded subset is visible.
     */
    fun inbox(asCoach: Boolean): StateFlow<Inbox>

    /** Conversations with someone whose name contains [name], also those too old for the [inbox]. */
    suspend fun search(asCoach: Boolean, name: String): List<QueryThread>

    /** One conversation, which stays unread. */
    suspend fun thread(threadId: String): QueryThread

    /** Asks for the inboxes again now, for a "Retry" button. */
    fun refreshInbox()

    /**
     * The coach's numbers, again each time their inbox changes. They count every
     * conversation, while [inbox] holds only the newest ones. Emits nothing until
     * the numbers have loaded.
     */
    fun coachStats(): Flow<ThreadStats>

    /**
     * The conversation, oldest first, and again each time a message is added
     * by either side, for as long as it is collected. Collecting it is
     * "opening" the thread: it clears the thread's unread marker.
     *
     * Fails if the conversation can't be loaded. Once it has been, a lost
     * connection only delays new messages.
     */
    fun messages(threadId: String): Flow<List<QueryMessage>>

    /** Repeating a [requestId] does not send the message again; see [RequestIds]. */
    suspend fun sendMessage(threadId: String, text: String, senderIsCoach: Boolean, requestId: String): QueryMessage

    /** Like [sendMessage], for a photo uploaded with [ProfileImageRepository]. */
    suspend fun sendPhoto(threadId: String, photoRef: String, senderIsCoach: Boolean, requestId: String): QueryMessage

    /** The coach proposes one of their free times. The learner answers by booking it. */
    suspend fun suggestTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage

    /** Takes back what [suggestTime] suggested, with a message that says so. */
    suspend fun takeBackTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage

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
