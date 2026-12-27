package com.example.coach.core.data

import com.example.coach.core.model.Booking
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The signed-in person's next sessions on this phone. They show when and where to be, also without a connection. */
class SavedSessions(private val cache: AccountCache) {

    private val _changes = MutableStateFlow(0)

    /** Goes up when newer ones were kept. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    /** Those that aren't over yet, soonest first. They may have changed since. */
    fun load(asCoach: Boolean): List<Booking> {
        val now = Clock.System.now().toEpochMilliseconds()
        return cache.load<List<Booking>>(key(asCoach)).orEmpty().filter { it.endsAtEpochMs > now }
    }

    /** Whether they were ever loaded for this role on this phone, even if there were none. */
    fun isKept(asCoach: Boolean): Boolean = cache.load<List<Booking>>(key(asCoach)) != null

    suspend fun saving(asCoach: Boolean, fetch: suspend () -> List<Booking>): List<Booking> =
        cache.saving(key(asCoach), fetch).also { _changes.update { it + 1 } }

    private fun key(asCoach: Boolean) = if (asCoach) "sessions.coach" else "sessions.coachee"
}
