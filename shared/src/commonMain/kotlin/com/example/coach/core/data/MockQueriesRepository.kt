package com.example.coach.core.data

import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import com.example.coach.core.model.isWith
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory threads/messages. There is no real auth, so perspective is
 * faked: threads whose coachee is [SELF_COACHEE_NAME] belong to the
 * signed-in coachee's "sent" inbox, everything else is treated as the
 * signed-in coach's "received" inbox.
 */
class MockQueriesRepository : QueriesRepository {

    private val now = Clock.System.now().toEpochMilliseconds()

    private val messagesByThread = MutableStateFlow(
        mapOf(
            "t1" to listOf(
                QueryMessage("m1", "t1", senderIsCoach = false, text = "Hi! I want to start guitar from scratch. Do you take complete beginners?", sentAtEpochMs = now - 86_400_000L * 2),
                QueryMessage("m2", "t1", senderIsCoach = true, text = "Absolutely — most of my students start from zero. First session is a free trial.", sentAtEpochMs = now - 86_400_000L * 2 + 3_600_000L)
            ),
            "t2" to listOf(
                QueryMessage("m3", "t2", senderIsCoach = false, text = "Is your yoga batch suitable for someone with lower-back issues?", sentAtEpochMs = now - 3_600_000L * 5)
            ),
            "t3" to listOf(
                QueryMessage("m4", "t3", senderIsCoach = false, text = "I am interested in your services. Can you please share more details about it?", sentAtEpochMs = now - 3_600_000L * 2)
            )
        )
    )

    private val allThreads = MutableStateFlow(
        listOf(
            QueryThread("t1", coachId = "c1", coachName = "Aarav Mehta", coacheeName = SELF_COACHEE_NAME, lastMessagePreview = "Absolutely — most of my students start from zero. First session is a free trial.", lastMessageAtEpochMs = now - 86_400_000L * 2 + 3_600_000L, unread = true),
            QueryThread("t2", coachId = "c4", coachName = "Ananya Rao", coacheeName = SELF_COACHEE_NAME, lastMessagePreview = "Is your yoga batch suitable for someone with lower-back issues?", lastMessageAtEpochMs = now - 3_600_000L * 5),
            QueryThread("t3", coachId = "self", coachName = "Coach", coacheeName = "Suchitra Prusti", lastMessagePreview = "I am interested in your services. Can you please share more details about it?", lastMessageAtEpochMs = now - 3_600_000L * 2, unread = true)
        )
    )

    private val coacheeInbox = MutableStateFlow<Inbox>(Inbox.Loading)
    private val coachInbox = MutableStateFlow<Inbox>(Inbox.Loading)
    private var nextId = 100

    init {
        refreshViews()
    }

    override fun inbox(asCoach: Boolean): StateFlow<Inbox> =
        if (asCoach) coachInbox.asStateFlow() else coacheeInbox.asStateFlow()

    override fun refreshInbox() = Unit

    override suspend fun search(asCoach: Boolean, name: String): List<QueryThread> =
        (inbox(asCoach).value as? Inbox.Loaded)?.threads.orEmpty().filter { it.isWith(name, asCoach) }

    override suspend fun thread(threadId: String): QueryThread = allThreads.value.first { it.id == threadId }

    override fun coachStats(): Flow<ThreadStats> = combine(allThreads, messagesByThread) { all, messages ->
        val threads = all.filter { it.coacheeName != SELF_COACHEE_NAME }
        val replied = threads.count { thread -> messages[thread.id].orEmpty().any { it.senderIsCoach } }
        ThreadStats(
            total = threads.size,
            unread = threads.count { it.unread },
            replyRatePercent = if (threads.isEmpty()) null else replied * 100 / threads.size
        )
    }

    override fun messages(threadId: String): Flow<List<QueryMessage>> = flow {
        delay(300)
        // Opening a thread clears its unread marker.
        allThreads.value = allThreads.value.map {
            if (it.id == threadId) it.copy(unread = false) else it
        }
        refreshViews()
        emitAll(messagesByThread.map { it[threadId].orEmpty() }.distinctUntilChanged())
    }

    private fun addMessage(message: QueryMessage) = messagesByThread.update {
        it + (message.threadId to it[message.threadId].orEmpty() + message)
    }

    override suspend fun sendMessage(
        threadId: String,
        text: String,
        senderIsCoach: Boolean,
        requestId: String
    ): QueryMessage = send(threadId, text, senderIsCoach)

    override suspend fun sendPhoto(
        threadId: String,
        photoRef: String,
        senderIsCoach: Boolean,
        requestId: String
    ): QueryMessage = send(threadId, "📷 Photo", senderIsCoach, photoRef)

    override suspend fun suggestTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage =
        send(threadId, "How about this time?", senderIsCoach = true, suggestedStartsAtEpochMs = startsAtEpochMs)

    override suspend fun takeBackTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage =
        send(threadId, "That time doesn't work for me after all.", senderIsCoach = true, withdrawnStartsAtEpochMs = startsAtEpochMs)

    private suspend fun send(
        threadId: String,
        text: String,
        senderIsCoach: Boolean,
        photoRef: String? = null,
        suggestedStartsAtEpochMs: Long? = null,
        withdrawnStartsAtEpochMs: Long? = null
    ): QueryMessage {
        delay(300)
        val message = QueryMessage(
            id = "m${nextId++}",
            threadId = threadId,
            senderIsCoach = senderIsCoach,
            text = text,
            sentAtEpochMs = Clock.System.now().toEpochMilliseconds(),
            photoRef = photoRef,
            suggestedStartsAtEpochMs = suggestedStartsAtEpochMs,
            withdrawnStartsAtEpochMs = withdrawnStartsAtEpochMs
        )
        addMessage(message)
        allThreads.value = allThreads.value.map {
            if (it.id == threadId) {
                it.copy(lastMessagePreview = text, lastMessageAtEpochMs = message.sentAtEpochMs)
            } else {
                it
            }
        }
        refreshViews()
        return message
    }

    override suspend fun createThread(
        coachId: String,
        coachName: String,
        coacheeName: String,
        firstMessage: String
    ): QueryThread {
        delay(400)
        val createdAt = Clock.System.now().toEpochMilliseconds()

        // Idempotent per (coachId, coacheeName): re-sending interest to the same
        // coach appends to the existing conversation instead of forking a thread.
        val existing = allThreads.value.firstOrNull {
            it.coachId == coachId && it.coacheeName == coacheeName
        }
        if (existing != null) {
            addMessage(
                QueryMessage("m${nextId++}", existing.id, senderIsCoach = false, text = firstMessage, sentAtEpochMs = createdAt)
            )
            val updated = existing.copy(lastMessagePreview = firstMessage, lastMessageAtEpochMs = createdAt)
            allThreads.value = allThreads.value.map { if (it.id == existing.id) updated else it }
            refreshViews()
            return updated
        }

        val thread = QueryThread(
            id = "t${nextId++}",
            coachId = coachId,
            coachName = coachName,
            coacheeName = coacheeName,
            lastMessagePreview = firstMessage,
            lastMessageAtEpochMs = createdAt
        )
        addMessage(
            QueryMessage("m${nextId++}", thread.id, senderIsCoach = false, text = firstMessage, sentAtEpochMs = createdAt)
        )
        allThreads.value = listOf(thread) + allThreads.value
        refreshViews()
        return thread
    }

    private fun refreshViews() {
        val all = allThreads.value.sortedByDescending { it.lastMessageAtEpochMs }
        coacheeInbox.value = Inbox.Loaded(all.filter { it.coacheeName == SELF_COACHEE_NAME })
        coachInbox.value = Inbox.Loaded(all.filter { it.coacheeName != SELF_COACHEE_NAME })
    }

    companion object {
        /** Placeholder identity for the signed-in coachee until real auth exists. */
        const val SELF_COACHEE_NAME = "You"
    }
}
