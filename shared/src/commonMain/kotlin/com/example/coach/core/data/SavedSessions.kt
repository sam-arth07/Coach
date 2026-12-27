package com.example.coach.core.data

import com.example.coach.core.model.Booking
import kotlin.time.Clock

/** The signed-in person's next sessions on this phone. They show when and where to be, also without a connection. */
class SavedSessions(private val cache: AccountCache) {

    /** Those that aren't over yet, soonest first. They may have changed since. */
    fun load(asCoach: Boolean): List<Booking> {
        val now = Clock.System.now().toEpochMilliseconds()
        return cache.load<List<Booking>>(key(asCoach)).orEmpty().filter { it.endsAtEpochMs > now }
    }

    suspend fun saving(asCoach: Boolean, fetch: suspend () -> List<Booking>): List<Booking> = cache.saving(key(asCoach), fetch)

    private fun key(asCoach: Boolean) = if (asCoach) "sessions.coach" else "sessions.coachee"
}
