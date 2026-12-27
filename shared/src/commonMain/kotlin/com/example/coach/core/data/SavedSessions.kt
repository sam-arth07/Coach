package com.example.coach.core.data

import com.example.coach.core.model.Booking
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionStore
import kotlin.time.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Enough for weeks, and small enough to read at launch. */
private const val MAX_SAVED = 30

@Serializable
private data class SavedList(val userId: String, val sessions: List<Booking>)

/**
 * The signed-in person's next sessions, kept on the phone. They show when and where to be
 * while the backend wakes up, and without a connection.
 */
class SavedSessions(private val store: SessionStore, private val session: SessionManager) {

    private val json = Json { ignoreUnknownKeys = true }

    /** Those that aren't over yet, soonest first. They may have changed since. */
    fun load(asCoach: Boolean): List<Booking> {
        val userId = session.account?.userId ?: return emptyList()
        // What another version of the app wrote may be unreadable. Then there is nothing to show until they load.
        val saved = store.readCache(key(asCoach))?.let { runCatching { json.decodeFromString<SavedList>(it) }.getOrNull() }
        val now = Clock.System.now().toEpochMilliseconds()
        return saved?.takeIf { it.userId == userId }?.sessions.orEmpty().filter { it.endsAtEpochMs > now }
    }

    /** Keeps what [fetch] gives, unless someone else is signed in by then. */
    suspend fun saving(asCoach: Boolean, fetch: suspend () -> List<Booking>): List<Booking> {
        val userId = session.account?.userId
        val sessions = fetch()
        if (userId != null && session.account?.userId == userId) {
            store.writeCache(key(asCoach), json.encodeToString(SavedList(userId, sessions.take(MAX_SAVED))))
        }
        return sessions
    }

    private fun key(asCoach: Boolean) = if (asCoach) "sessions.coach" else "sessions.coachee"
}
