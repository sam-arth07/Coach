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
}
