package com.example.coach.core.data

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.network.CreateThreadRequestBody
import com.example.coach.core.network.HasReplyResponse
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.SendMessageRequestBody
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.userIdAs
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private const val INBOX_POLL_MS = 10_000L
private const val CHAT_POLL_MS = 3_000L

/**
 * 🔒 everything here requires auth. The backend has no push, so live data is
 * polled, but only while the app is on screen ([AppVisibility]) and something
 * collects it. All screens share one inbox poll per role. An open chat has its
 * own, which asks only for messages after the last one it has. The inbox is
 * dropped when nobody watches it and restarted per signed-in person, so it
 * never carries over from one account to the next.
 */
class RemoteQueriesRepository(
    private val client: HttpClient,
    private val session: SessionManager,
    private val visibility: AppVisibility,
    private val scope: CoroutineScope
) : QueriesRepository {

    private val coachThreadsFlow: StateFlow<List<QueryThread>> by lazy { pollingThreads(asCoach = true) }
    private val coacheeThreadsFlow: StateFlow<List<QueryThread>> by lazy { pollingThreads(asCoach = false) }

    /** Goes up when something done here changed the inbox, so it is fetched now and not at the next poll. */
    private val inboxChanges = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun pollingThreads(asCoach: Boolean): StateFlow<List<QueryThread>> =
        session.userIdAs(if (asCoach) UserRole.COACH else UserRole.COACHEE)
            .flatMapLatest { userId -> if (userId == null) flowOf(emptyList()) else pollInbox(asCoach) }
            .stateIn(
                scope,
                SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
                emptyList()
            )

    private fun pollInbox(asCoach: Boolean): Flow<List<QueryThread>> = channelFlow {
        combine(visibility.isVisible, inboxChanges) { isVisible, _ -> isVisible }.collectLatest { isVisible ->
            while (isVisible) {
                try {
                    send(fetchInbox(asCoach))
                } catch (e: CancellationException) {
                    throw e
                } catch (@Suppress("SwallowedException") e: Exception) {
                    // The last inbox stays on screen, and the next poll tries again.
                }
                delay(INBOX_POLL_MS)
            }
        }
    }

    private suspend fun fetchInbox(asCoach: Boolean): List<QueryThread> =
        client.get("/me/threads") {
            parameter("as", if (asCoach) "coach" else "coachee")
            parameter("limit", 100)
        }.bodyOrThrow<PagedResponse<QueryThread>>().items

    override fun threads(asCoach: Boolean): StateFlow<List<QueryThread>> =
        if (asCoach) coachThreadsFlow else coacheeThreadsFlow

    override fun messages(threadId: String): Flow<List<QueryMessage>> = channelFlow {
        var known: List<QueryMessage>? = null
        visibility.isVisible.collectLatest { isVisible ->
            while (isVisible) {
                try {
                    val added = fetchMessages(threadId, after = known?.lastOrNull()?.id)
                    // A backend without "after" sends the whole conversation again.
                    val merged = (known.orEmpty() + added).distinctBy { it.id }
                    // The fetch also marked them as read, which the inbox shows.
                    if (merged.size != known?.size) inboxChanges.update { it + 1 }
                    known = merged
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (known == null) throw e
                }
                send(known)
                delay(CHAT_POLL_MS)
            }
        }
    }.distinctUntilChanged()

    private suspend fun fetchMessages(threadId: String, after: String?): List<QueryMessage> =
        client.get("/threads/$threadId/messages") {
            // Left out of the URL when null.
            parameter("after", after)
        }.bodyOrThrow()

    override suspend fun hasCoachReplied(threadId: String): Boolean =
        client.get("/threads/$threadId/has-reply").bodyOrThrow<HasReplyResponse>().hasReply

    override suspend fun sendMessage(threadId: String, text: String, senderIsCoach: Boolean): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(SendMessageRequestBody(text))
        }.bodyOrThrow<QueryMessage>().also { inboxChanges.update { it + 1 } }

    override suspend fun createThread(
        coachId: String,
        coachName: String,
        coacheeName: String,
        firstMessage: String
    ): QueryThread =
        client.post("/threads") {
            setBody(CreateThreadRequestBody(coachId, coachName, coacheeName, firstMessage))
        }.bodyOrThrow<QueryThread>().also { inboxChanges.update { it + 1 } }
}
