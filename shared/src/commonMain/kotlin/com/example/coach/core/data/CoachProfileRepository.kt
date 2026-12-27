package com.example.coach.core.data

import com.example.coach.core.model.CoachProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * The signed-in coach's own profile. Exposed as a StateFlow so the coach home
 * screen recomputes completion live when the edit screen saves.
 */
interface CoachProfileRepository {
    val profile: StateFlow<CoachProfile>

    /**
     * The profile as this phone last had it, to show until [profile] has loaded. It may be
     * out of date, so never build what is saved from it.
     */
    fun savedProfile(): CoachProfile? = null

    /**
     * Replaces the whole profile, so build [profile] from a loaded one.
     *
     * @throws com.example.coach.core.session.AccountDataException if the
     * current profile was never loaded: saving then would erase it.
     */
    suspend fun update(profile: CoachProfile)

    /**
     * Suspends until [profile] holds real data at least once. The mock has
     * data synchronously from construction (no-op); the remote
     * implementation fetches `GET /me/coach-profile` in the background and
     * this is the seam callers reading [profile] synchronously (`.value`,
     * not `.collect`) must await first to avoid racing that fetch.
     * If that fetch failed, this tries again.
     *
     * @throws com.example.coach.core.session.AccountDataException if the profile couldn't be loaded.
     */
    suspend fun ensureLoaded()

    /** Fetches [profile] again, for when something else changed it on the backend. */
    suspend fun reload()
}
