package com.example.coach.core.model

import com.example.coach.core.time.hourIn
import com.example.coach.core.time.isWeekendIn
import kotlinx.datetime.TimeZone

/**
 * When a coach can be booked, for the lists of coaches.
 *
 * @param freeAt When in the week they have free times, in the phone's zone. Empty if the backend didn't say.
 */
data class NextFree(val startsAtEpochMs: Long, val freeAt: Set<PartOfWeek> = emptySet())

/** For people who fit sessions around their work. The names are the backend's. */
enum class PartOfWeek(val label: String) {
    WEEKDAY_MORNING("Weekday mornings"),
    WEEKDAY_AFTERNOON("Weekday afternoons"),
    WEEKDAY_EVENING("Weekday evenings"),
    WEEKEND_MORNING("Weekend mornings"),
    WEEKEND_AFTERNOON("Weekend afternoons"),
    WEEKEND_EVENING("Weekend evenings");

    companion object {
        /** The same as the backend's: mornings start at 5 and end at 12, afternoons end at 5 PM. Null at night. */
        fun of(epochMs: Long, timeZone: TimeZone): PartOfWeek? {
            val hour = epochMs.hourIn(timeZone)
            if (hour < 5) return null
            val part = if (hour < 12) {
                0
            } else if (hour < 17) {
                1
            } else {
                2
            }
            return entries[part + if (epochMs.isWeekendIn(timeZone)) 3 else 0]
        }
    }
}
