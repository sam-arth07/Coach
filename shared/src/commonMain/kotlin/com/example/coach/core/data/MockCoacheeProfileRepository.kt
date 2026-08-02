package com.example.coach.core.data

import com.example.coach.core.model.CoacheeProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockCoacheeProfileRepository : CoacheeProfileRepository {
    private val _profile = MutableStateFlow(CoacheeProfile())
    override val profile: StateFlow<CoacheeProfile> = _profile.asStateFlow()

    override suspend fun update(profile: CoacheeProfile) {
        delay(500)
        _profile.value = profile
    }

    override suspend fun ensureLoaded() {
        // In-memory since construction — nothing to await.
    }
}
