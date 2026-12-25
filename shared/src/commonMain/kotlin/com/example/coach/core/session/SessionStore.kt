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

    override fun clear() {
        settings.remove(KEY)
    }

    private companion object {
        const val KEY = "coach.session"
    }
}

class InMemorySessionStore(private var record: SessionRecord? = null) : SessionStore {
    override fun load(): SessionRecord? = record

    override fun save(record: SessionRecord) {
        this.record = record
    }

    override fun clear() {
        record = null
    }
}
