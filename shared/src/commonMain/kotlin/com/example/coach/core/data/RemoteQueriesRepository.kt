package com.example.coach.core.data

import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import com.example.coach.core.network.CreateThreadRequestBody
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.SendMessageRequestBody
import com.example.coach.core.network.SendPhotoRequestBody
import com.example.coach.core.network.SuggestTimeRequestBody
import com.example.coach.core.network.TakeBackTimeRequestBody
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
import kotlinx.coroutines.flow.filterIsInstance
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
 * never carries over from one account to the next. Until it loads, it holds the
 * chats that [AccountCache] kept.
 */
class RemoteQueriesRepository(
    private val client: HttpClient,
    private val session: SessionManager,
    private val visibility: AppVisibility,
    private val cache: AccountCache,
    private val scope: CoroutineScope
) : QueriesRepository {

    private val coachInbox: StateFlow<Inbox> by lazy { pollingInbox(asCoach = true) }
    private val coacheeInbox: StateFlow<Inbox> by lazy { pollingInbox(asCoach = false) }

    /** Goes up when something done here changed the inbox, so it is fetched now and not at the next poll. */
    private val inboxChanges = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun pollingInbox(asCoach: Boolean): StateFlow<Inbox> =
        session.userIdAs(if (asCoach) UserRole.COACH else UserRole.COACHEE)
            .flatMapLatest { userId -> if (userId == null) flowOf(Inbox.Loaded(emptyList())) else pollInbox(asCoach) }
            .stateIn(
                scope,
                SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
                Inbox.Loading
            )

    private fun pollInbox(asCoach: Boolean): Flow<Inbox> = channelFlow {
        var hasLoaded = false
        val key = if (asCoach) "chats.coach" else "chats.coachee"
        val saved = cache.load<List<QueryThread>>(key).orEmpty()
        combine(visibility.isVisible, inboxChanges) { isVisible, _ -> isVisible }.collectLatest { isVisible ->
            if (!hasLoaded) send(if (saved.isEmpty()) Inbox.Loading else Inbox.Loaded(saved, isSaved = true))
            while (isVisible) {
                try {
                    send(Inbox.Loaded(cache.saving(key) { fetchInbox(asCoach) }))
                    hasLoaded = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // An inbox that did load stays on screen. The next poll tries again either way.
                    if (!hasLoaded) {
                        send(
                            if (saved.isEmpty()) {
                                Inbox.Failed(e.message ?: "Couldn't load your conversations")
                            } else {
                                Inbox.Loaded(saved, isSaved = true, isOutOfDate = true)
                            }
                        )
                    }
                }
                delay(INBOX_POLL_MS)
            }
        }
    }

    private suspend fun fetchInbox(asCoach: Boolean, name: String? = null): List<QueryThread> =
        client.get("/me/threads") {
            parameter("as", if (asCoach) "coach" else "coachee")
            parameter("limit", INBOX_SIZE)
            // Left out of the URL when null.
            parameter("q", name)
        }.bodyOrThrow<PagedResponse<QueryThread>>().items

    override fun inbox(asCoach: Boolean): StateFlow<Inbox> = if (asCoach) coachInbox else coacheeInbox

    override suspend fun search(asCoach: Boolean, name: String): List<QueryThread> = fetchInbox(asCoach, name)

    override suspend fun thread(threadId: String): QueryThread = client.get("/threads/$threadId").bodyOrThrow()

    override fun refreshInbox() = inboxChanges.update { it + 1 }

    override fun coachStats(): Flow<ThreadStats> = channelFlow {
        val loadedInbox = coachInbox.filterIsInstance<Inbox.Loaded>()
        combine(visibility.isVisible, loadedInbox) { isVisible, _ -> isVisible }.collectLatest { isVisible ->
            var isStale = true
            while (isVisible && isStale) {
                try {
                    send(client.get("/me/threads/stats").bodyOrThrow<ThreadStats>())
                    isStale = false
                } catch (e: CancellationException) {
                    throw e
                } catch (@Suppress("SwallowedException") e: Exception) {
                    // The last numbers stay on screen until this works.
                    delay(INBOX_POLL_MS)
                }
            }
        }
    }

    override fun messages(threadId: String): Flow<List<QueryMessage>> = channelFlow {
        var known: List<QueryMessage>? = null
        visibility.isVisible.collectLatest { isVisible ->
            while (isVisible) {
                try {
                    val added = fetchMessages(threadId, after = known?.lastOrNull()?.id)
                    // A backend without "after" sends the whole conversation again.
                    val merged = (known.orEmpty() + added).distinctBy { it.id }
                    // The fetch also marked them as read, which the inbox shows.
                    if (merged.size != known?.size) refreshInbox()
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

    override suspend fun sendMessage(
        threadId: String,
        text: String,
        senderIsCoach: Boolean,
        requestId: String
    ): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(SendMessageRequestBody(text, requestId))
        }.bodyOrThrow<QueryMessage>().also { refreshInbox() }

    override suspend fun sendPhoto(
        threadId: String,
        photoRef: String,
        senderIsCoach: Boolean,
        requestId: String
    ): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(SendPhotoRequestBody(photoRef, requestId))
        }.bodyOrThrow<QueryMessage>().also { refreshInbox() }

    override suspend fun suggestTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(SuggestTimeRequestBody(startsAtEpochMs, requestId))
        }.bodyOrThrow<QueryMessage>().also { refreshInbox() }

    override suspend fun takeBackTime(threadId: String, startsAtEpochMs: Long, requestId: String): QueryMessage =
        client.post("/threads/$threadId/messages") {
            setBody(TakeBackTimeRequestBody(startsAtEpochMs, requestId))
        }.bodyOrThrow<QueryMessage>().also { refreshInbox() }

    override suspend fun createThread(
        coachId: String,
        coachName: String,
        coacheeName: String,
        firstMessage: String
    ): QueryThread =
        client.post("/threads") {
            setBody(CreateThreadRequestBody(coachId, coachName, coacheeName, firstMessage))
        }.bodyOrThrow<QueryThread>().also { refreshInbox() }
}
