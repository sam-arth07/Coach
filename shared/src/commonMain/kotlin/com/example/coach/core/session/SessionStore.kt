package com.example.coach.core.session

import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the app remembers about an account between launches, so opening it
 * doesn't need our backend. Nothing secret: Clerk's SDK stores the credentials.
 */
@Serializable
data class SessionRecord(
    val userId: String,
    val role: UserRole,
    val isOnboarded: Boolean
)

interface SessionStore {
    fun load(): SessionRecord?
    fun save(record: SessionRecord)

    /** Something to show the signed-in person until the backend answers. */
    fun readCache(key: String): String?
    fun writeCache(key: String, value: String)

    /** Forgets the record and everything in the cache. */
    fun clear()
}

/** SharedPreferences on Android, NSUserDefaults on iOS. */
class SettingsSessionStore(private val settings: Settings) : SessionStore {

    // An unreadable record (e.g. written by a newer app version) counts as
    // none: the account is then looked up from the backend again.
    override fun load(): SessionRecord? =
        settings.getStringOrNull(KEY)?.let { stored ->
            runCatching { Json.decodeFromString<SessionRecord>(stored) }.getOrNull()
        }

    override fun save(record: SessionRecord) {
        settings.putString(KEY, Json.encodeToString(record))
    }

    override fun readCache(key: String): String? = settings.getStringOrNull(CACHE + key)

    override fun writeCache(key: String, value: String) = settings.putString(CACHE + key, value)

    override fun clear() {
        settings.remove(KEY)
        settings.keys.filter { it.startsWith(CACHE) }.forEach(settings::remove)
    }

    private companion object {
        const val KEY = "coach.session"
        const val CACHE = "coach.cache."
    }
}

class InMemorySessionStore(private var record: SessionRecord? = null) : SessionStore {
    private val cache = mutableMapOf<String, String>()

    override fun load(): SessionRecord? = record

    override fun save(record: SessionRecord) {
        this.record = record
    }

    override fun readCache(key: String): String? = cache[key]

    override fun writeCache(key: String, value: String) {
        cache[key] = value
    }

    override fun clear() {
        record = null
        cache.clear()
    }
}
