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

    /** Verified mobile number captured during onboarding; null until OTP verification succeeds. */
    val phoneNumber: StateFlow<String?>

    fun setActiveRole(role: UserRole)
    fun setPhoneNumber(number: String)
}

class InMemoryUserSessionRepository : UserSessionRepository {
    private val _activeRole = MutableStateFlow<UserRole?>(null)
    override val activeRole: StateFlow<UserRole?> = _activeRole.asStateFlow()

    private val _phoneNumber = MutableStateFlow<String?>(null)
    override val phoneNumber: StateFlow<String?> = _phoneNumber.asStateFlow()

    override fun setActiveRole(role: UserRole) {
        _activeRole.value = role
    }

    override fun setPhoneNumber(number: String) {
        _phoneNumber.value = number
    }
}
