package com.example.coach.core.data

import com.example.coach.core.model.CoacheeProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * The signed-in coachee's own profile. StateFlow so the home header greeting
 * and avatar update live when the profile screen saves.
 */
interface CoacheeProfileRepository {
    val profile: StateFlow<CoacheeProfile>

    /** See [CoachProfileRepository.update]: throws rather than save over a profile that was never loaded. */
    suspend fun update(profile: CoacheeProfile)

    /** See [CoachProfileRepository.ensureLoaded] — same seam, coachee side. */
    suspend fun ensureLoaded()
}
