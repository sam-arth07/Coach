package com.example.coach.core.data

import com.example.coach.core.network.MeResponse
import com.example.coach.core.network.SetRoleRequest
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.session.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/**
 * Role selection/lookup against the backend — Clerk owns sign-in, but this
 * backend owns COACH/COACHEE role assignment (Clerk has no such concept).
 * See handoff doc "Auth". Not one of the 7 interfaces the guide enumerates,
 * but required by the same "Auth" section — flagged here rather than bolted
 * onto [com.example.coach.core.session.UserSessionRepository], which is a
 * pure local-state holder by design.
 */
interface UserRepository {
    /** `GET /me` — roles the signed-in Clerk user already has, if any. */
    suspend fun getRoles(): List<UserRole>

    /** `POST /me/role` — records the role chosen on the Welcome screen. */
    suspend fun setRole(role: UserRole)
}

/** No backend in mock mode — every phone number is treated as a fresh sign-up. */
class MockUserRepository : UserRepository {
    override suspend fun getRoles(): List<UserRole> = emptyList()
    override suspend fun setRole(role: UserRole) = Unit
}

class RemoteUserRepository(private val client: HttpClient) : UserRepository {
    override suspend fun getRoles(): List<UserRole> =
        client.get("/me").bodyOrThrow<MeResponse>().roles

    override suspend fun setRole(role: UserRole) {
        client.post("/me/role") { setBody(SetRoleRequest(role)) }.bodyOrThrow<MeResponse>()
    }
}
