package com.example.coach.core.data

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.network.CreateThreadRequestBody
import com.example.coach.core.network.HasReplyResponse
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.SendMessageRequestBody
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

private const val POLL_INTERVAL_MS = 10_000L

/**
 * 🔒 everything here requires auth. `threads(asCoach)` has no HTTP push
 * equivalent, so it's backed by a poll loop — see handoff doc §"Live data
 * over HTTP" option 1. `stateIn(WhileSubscribed)` means the loop only runs
 * while a screen actually observes it (no background polling once the user
 * navigates away).
 */
class RemoteQueriesRepository(
    private val client: HttpClient,
    private val scope: CoroutineScope
) : QueriesRepository {

    private val coachThreadsFlow: StateFlow<List<QueryThread>> by lazy { pollingThreads(asCoach = true) }
    private val coacheeThreadsFlow: StateFlow<List<QueryThread>> by lazy { pollingThreads(asCoach = false) }

    private fun pollingThreads(asCoach: Boolean): StateFlow<List<QueryThread>> =
        flow {
            var last = emptyList<QueryThread>()
            while (true) {
                val fetched = runCatching {
                    client.get("/me/threads") {
                        parameter("as", if (asCoach) "coach" else "coachee")
                        parameter("limit", 100)
                    }.bodyOrThrow<PagedResponse<QueryThread>>().items
                }.getOrNull()
                if (fetched != null) last = fetched
                emit(last)
                delay(POLL_INTERVAL_MS)
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    override fun threads(asCoach: Boolean): StateFlow<List<QueryThread>> =
        if (asCoach) coachThreadsFlow else coacheeThreadsFlow

    override suspend fun getMessages(threadId: String): List<QueryMessage> =
        client.get("/threads/$threadId/messages").bodyOrThrow()

    override suspend fun hasCoachReplied(threadId: String): Boolean =
        client.get("/threads/$threadId/has-reply").bodyOrThrow<HasReplyResponse>().hasReply

    override suspend fun sendMessage(threadId: String, text: String, senderIsCoach: Boolean): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(SendMessageRequestBody(text))
        }.bodyOrThrow()

    override suspend fun createThread(
        coachId: String,
        coachName: String,
        coacheeName: String,
        firstMessage: String
    ): QueryThread =
        client.post("/threads") {
            setBody(CreateThreadRequestBody(coachId, coachName, coacheeName, firstMessage))
        }.bodyOrThrow()
}
