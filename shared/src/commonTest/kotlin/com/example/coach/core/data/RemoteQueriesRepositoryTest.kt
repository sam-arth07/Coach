package com.example.coach.core.data

import com.example.coach.core.auth.AuthState
import com.example.coach.core.auth.NoOpAuthTokenProvider
import com.example.coach.core.model.Inbox
import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import com.example.coach.core.network.PagedResponse
import com.example.coach.core.network.configureCoachClient
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.FakeAuthClient
import com.example.coach.core.session.FakeUserRepository
import com.example.coach.core.session.InMemorySessionStore
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteQueriesRepositoryTest {

    /** A backend with one thread, "t1", seen by its coachee. */
    private class Backend(var supportsAfter: Boolean = true) {
        val messages = mutableListOf<QueryMessage>()
        var unread = false
        var isDown = false
        val chatRequests = mutableListOf<String?>()
        var inboxRequests = 0
        val searches = mutableListOf<String?>()
        var statsRequests = 0
        var areStatsDown = false

        fun add(text: String, senderIsCoach: Boolean = true) =
            QueryMessage("m${messages.size + 1}", "t1", senderIsCoach, text, sentAtEpochMs = 0).also {
                messages += it
                if (senderIsCoach) unread = true
            }

        fun inbox() = PagedResponse(
            listOf(QueryThread("t1", "c1", "Asha", "Ravi", messages.lastOrNull()?.text.orEmpty(), 0, unread)),
            total = 1
        )

        fun messagesAfter(after: String?): List<QueryMessage> {
            unread = false
            return if (supportsAfter) messages.drop(messages.indexOfFirst { it.id == after } + 1) else messages
        }
    }

    private val backend = Backend()
    private val store = InMemorySessionStore()
    private val visibility = AppVisibility().apply { onShown() }

    private fun TestScope.repository(
        role: UserRole = UserRole.COACHEE,
        auth: AuthState = AuthState.SignedIn("user-1", null)
    ): RemoteQueriesRepository {
        val config = MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val path = request.url.encodedPath
                // Counted before failing, so that attempts made while offline show up too.
                if (path == "/me/threads") {
                    backend.inboxRequests++
                    backend.searches += request.url.parameters["q"]
                }
                if (path == "/me/threads/stats") backend.statsRequests++
                if (path == "/threads/t1/messages" && request.method == HttpMethod.Get) {
                    backend.chatRequests += request.url.parameters["after"]
                }
                if (backend.isDown) error("offline")
                if (path == "/me/threads/stats" && backend.areStatsDown) error("offline")
                val body = when {
                    path == "/me/threads/stats" -> Json.encodeToString(ThreadStats(1, 0, backend.messages.size))
                    path == "/threads/t1" -> Json.encodeToString(backend.inbox().items.single())
                    path == "/me/threads" -> Json.encodeToString(backend.inbox())
                    request.method == HttpMethod.Post -> Json.encodeToString(backend.add("sent", senderIsCoach = false))
                    else -> Json.encodeToString(backend.messagesAfter(request.url.parameters["after"]))
                }
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            }
        }
        val session = SessionManager(
            FakeAuthClient(auth),
            FakeUserRepository(listOf(role), setOf(role)),
            store,
            backgroundScope
        )
        val client = HttpClient(MockEngine(config)) { configureCoachClient(NoOpAuthTokenProvider()) }
        return RemoteQueriesRepository(client, session, visibility, AccountCache(store, session), backgroundScope)
    }

    /** Opens the chat and returns what it shows, kept up to date. */
    private fun TestScope.openChat(repository: RemoteQueriesRepository): List<String> {
        val shown = mutableListOf<String>()
        backgroundScope.launch {
            repository.messages("t1").collect { messages ->
                shown.clear()
                shown += messages.map { it.text }
            }
        }
        runCurrent()
        return shown
    }

    private fun StateFlow<Inbox>.threads() = (value as Inbox.Loaded).threads

    private fun TestScope.wait(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun openChatShowsRepliesAndAsksOnlyForNewOnes() = runTest {
        backend.add("one")
        val shown = openChat(repository())
        assertEquals(listOf("one"), shown)

        backend.add("two")
        wait(3_000)

        assertEquals(listOf("one", "two"), shown)
        wait(3_000)
        assertEquals(listOf(null, "m1", "m2"), backend.chatRequests)
    }

    @Test
    fun backendThatIgnoresTheCursorDoesNotCauseDuplicates() = runTest {
        backend.supportsAfter = false
        backend.add("one")
        val repository = repository()
        backgroundScope.launch { repository.inbox(asCoach = false).collect {} }
        runCurrent()
        val shown = openChat(repository)
        backend.add("two")
        wait(9_000)
        assertEquals(listOf("one", "two"), shown)
        // On start, when the chat opened and when "two" came, but not on every chat poll.
        assertEquals(3, backend.inboxRequests)
    }

    @Test
    fun hiddenAppNeitherPollsNorMarksAsRead() = runTest {
        backend.add("one")
        val shown = openChat(repository())
        visibility.onHidden()
        runCurrent()
        val requestsWhenHidden = backend.chatRequests.size

        backend.add("two")
        wait(60_000)
        assertEquals(requestsWhenHidden, backend.chatRequests.size)
        assertTrue(backend.unread)

        visibility.onShown()
        runCurrent()
        assertEquals(listOf("one", "two"), shown)
    }

    @Test
    fun lostConnectionOnlyDelaysMessages() = runTest {
        backend.add("one")
        val shown = openChat(repository())
        backend.isDown = true
        backend.add("two")
        wait(9_000)
        assertEquals(listOf("one"), shown)

        backend.isDown = false
        wait(3_000)
        assertEquals(listOf("one", "two"), shown)
    }

    @Test
    fun chatThatNeverLoadedFails() = runTest {
        backend.isDown = true
        val repository = repository()
        assertFails { repository.messages("t1").first() }
    }

    @Test
    fun readingAChatClearsItsUnreadDotRightAway() = runTest {
        backend.add("one")
        val repository = repository()
        val inbox = repository.inbox(asCoach = false)
        backgroundScope.launch { inbox.collect {} }
        runCurrent()
        assertTrue(inbox.threads().single().unread)

        openChat(repository)
        assertFalse(inbox.threads().single().unread)

        repository.sendMessage("t1", "sent", senderIsCoach = false, requestId = "r1")
        runCurrent()
        assertEquals("sent", inbox.threads().single().lastMessagePreview)
    }

    @Test
    fun inboxSurvivesALostConnectionAndStopsWhileHidden() = runTest {
        backend.add("one")
        val inbox = repository().inbox(asCoach = false)
        backgroundScope.launch { inbox.collect {} }
        runCurrent()

        backend.isDown = true
        wait(10_000)
        assertEquals(1, inbox.threads().size)
        assertEquals(2, backend.inboxRequests)

        visibility.onHidden()
        wait(60_000)
        assertEquals(2, backend.inboxRequests)
        assertEquals(1, inbox.threads().size)
    }

    @Test
    fun inboxThatNeverLoadedSaysSoUntilItDoes() = runTest {
        backend.isDown = true
        val repository = repository()
        val inbox = repository.inbox(asCoach = false)
        assertEquals(Inbox.Loading, inbox.value)
        backgroundScope.launch { inbox.collect {} }
        runCurrent()
        assertIs<Inbox.Failed>(inbox.value)

        // Without waiting for the next poll.
        backend.isDown = false
        repository.refreshInbox()
        runCurrent()
        assertEquals("t1", inbox.threads().single().id)
    }

    @Test
    fun chatsFromEarlierShowUntilTheNewestLoad() = runTest {
        backgroundScope.launch { repository().inbox(asCoach = false).collect {} }
        runCurrent()

        // The app starts again without a connection.
        backend.isDown = true
        val repository = repository()
        val inbox = repository.inbox(asCoach = false)
        backgroundScope.launch { inbox.collect {} }
        runCurrent()
        assertEquals("t1", inbox.threads().single().id)
        assertEquals(Inbox.Loaded(inbox.threads(), isSaved = true, isOutOfDate = true), inbox.value)

        backend.isDown = false
        repository.refreshInbox()
        runCurrent()
        assertEquals(Inbox.Loaded(inbox.threads()), inbox.value)
    }

    @Test
    fun someoneNotSignedInHasAnEmptyInbox() = runTest {
        val inbox = repository(auth = AuthState.SignedOut).inbox(asCoach = false)
        backgroundScope.launch { inbox.collect {} }
        runCurrent()
        assertEquals(emptyList(), inbox.threads())
        assertEquals(0, backend.inboxRequests)
    }

    @Test
    fun statsFollowTheInboxAndAreRetriedOnlyWhileTheAppIsVisible() = runTest {
        backend.areStatsDown = true
        val shown = mutableListOf<Int?>()
        val repository = repository(UserRole.COACH)
        backgroundScope.launch { repository.coachStats().collect { shown += it.replyRatePercent } }
        runCurrent()
        assertEquals(1, backend.statsRequests)

        visibility.onHidden()
        wait(60_000)
        assertEquals(1, backend.statsRequests)

        backend.areStatsDown = false
        visibility.onShown()
        runCurrent()
        assertEquals(listOf<Int?>(0), shown)

        val requests = backend.statsRequests
        wait(30_000)
        assertEquals(requests, backend.statsRequests)
        backend.add("new", senderIsCoach = false)
        wait(10_000)
        assertEquals(listOf<Int?>(0, 1), shown)
    }

    @Test
    fun searchesByNameAndGetsASingleThreadUnread() = runTest {
        backend.add("hello")
        val repository = repository()
        assertEquals("t1", repository.search(asCoach = false, name = "Ash & co").single().id)
        assertEquals(listOf<String?>("Ash & co"), backend.searches)
        assertTrue(repository.thread("t1").unread)
        assertTrue(backend.unread)
    }
}
