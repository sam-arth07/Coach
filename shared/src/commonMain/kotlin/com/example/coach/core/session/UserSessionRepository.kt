package com.example.coach.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the role the user picked on the Welcome screen so post-onboarding
 * navigation can branch to the right home screen. Kept as a single
 * `activeRole` so a future dual-role feature can add `availableRoles`
 * without breaking existing readers.
 */
interface UserSessionRepository {
    val activeRole: StateFlow<UserRole?>
    fun setActiveRole(role: UserRole)
}

class InMemoryUserSessionRepository : UserSessionRepository {
    private val _activeRole = MutableStateFlow<UserRole?>(null)
    override val activeRole: StateFlow<UserRole?> = _activeRole.asStateFlow()

    override fun setActiveRole(role: UserRole) {
        _activeRole.value = role
    }
}
