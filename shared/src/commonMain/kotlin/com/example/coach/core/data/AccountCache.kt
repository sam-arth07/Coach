package com.example.coach.core.data

import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionStore
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/** Enough to fill the first screen, and small enough to read at launch. */
internal const val MAX_CACHED = 30

@Serializable
private data class Cached(val userId: String, val json: String)

/**
 * What the backend last sent the signed-in person, kept on the phone. It shows while the
 * backend wakes up and without a connection, and may be out of date. Also what they typed but
 * didn't send ([ChatDrafts]).
 */
class AccountCache(private val store: SessionStore, private val session: SessionManager) {

    private val json = Json { ignoreUnknownKeys = true }

    /** What was kept for the signed-in person, or null. */
    fun <T> load(key: String, serializer: KSerializer<T>): T? {
        val stored = store.readCache(key) ?: return null
        // Another version of the app may have written something else. Then there is nothing to show yet.
        return runCatching {
            json.decodeFromString<Cached>(stored)
                .takeIf { it.userId == session.account?.userId }
                ?.let { json.decodeFromString(serializer, it.json) }
        }.getOrNull()
    }

    /** Keeps the first of what [fetch] gives, unless someone else is signed in by then. */
    suspend fun <T> saving(key: String, serializer: KSerializer<List<T>>, fetch: suspend () -> List<T>): List<T> {
        val userId = session.account?.userId
        val items = fetch()
        if (session.account?.userId == userId) save(key, serializer, items.take(MAX_CACHED))
        return items
    }

    /** Keeps [value] for the signed-in person. */
    fun <T> save(key: String, serializer: KSerializer<T>, value: T) {
        val userId = session.account?.userId ?: return
        store.writeCache(key, json.encodeToString(Cached(userId, json.encodeToString(serializer, value))))
    }
}

internal inline fun <reified T> AccountCache.load(key: String): T? = load(key, serializer<T>())

internal inline fun <reified T> AccountCache.save(key: String, value: T) = save(key, serializer<T>(), value)

internal suspend inline fun <reified T> AccountCache.saving(key: String, noinline fetch: suspend () -> List<T>): List<T> =
    saving(key, serializer<List<T>>(), fetch)
