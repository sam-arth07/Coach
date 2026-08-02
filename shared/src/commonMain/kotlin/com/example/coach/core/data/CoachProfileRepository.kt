package com.example.coach.core.data

import com.example.coach.core.model.CoachProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * The signed-in coach's own profile. Exposed as a StateFlow so the coach home
 * screen recomputes completion live when the edit screen saves.
 */
interface CoachProfileRepository {
    val profile: StateFlow<CoachProfile>
    suspend fun update(profile: CoachProfile)

    /**
     * Suspends until [profile] holds real data at least once. The mock has
     * data synchronously from construction (no-op); the remote
     * implementation fetches `GET /me/coach-profile` in the background and
     * this is the seam callers reading [profile] synchronously (`.value`,
     * not `.collect`) must await first to avoid racing that fetch.
     */
    suspend fun ensureLoaded()
}
