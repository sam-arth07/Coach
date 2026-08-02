package com.example.coach.core.session

import kotlinx.serialization.Serializable

/** GUEST is client-only — never sent to POST /me/role, backend only knows COACH/COACHEE. */
@Serializable
enum class UserRole {
    COACH,
    COACHEE,
    GUEST
}
