package com.example.coach.core.data

import com.example.coach.core.model.CoachProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockCoachProfileRepository : CoachProfileRepository {
    private val _profile = MutableStateFlow(CoachProfile())
    override val profile: StateFlow<CoachProfile> = _profile.asStateFlow()

    override suspend fun update(profile: CoachProfile) {
        delay(500)
        _profile.value = profile
    }

    override suspend fun ensureLoaded() {
        // In-memory since construction — nothing to await.
    }

    override suspend fun reload() = Unit
}
