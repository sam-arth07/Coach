package com.example.coach.core.data

import com.example.coach.core.network.MeResponse
import com.example.coach.core.network.ProfilePhotoResponse
import com.example.coach.core.network.SetRoleRequest
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.network.throwOnError
import com.example.coach.core.session.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/**
 * Role selection/lookup against the backend — Clerk owns sign-in, but this
 * backend owns COACH/COACHEE role assignment (Clerk has no such concept).
 * See handoff doc "Auth". Not one of the 7 interfaces the guide enumerates,
 * but required by the same "Auth" section — flagged here rather than bolted
 * onto [com.example.coach.core.session.SessionManager], which decides when
 * to make these calls but doesn't know how.
 */
interface UserRepository {
    /** `GET /me` — roles the signed-in Clerk user already has, if any. */
    suspend fun getRoles(): List<UserRole>

    /** The backend's id of the signed-in person, which is also their coach id. Clerk's is another one. */
    suspend fun getId(): String

    /** `POST /me/role` — records the role chosen on the Welcome screen. */
    suspend fun setRole(role: UserRole)

    /** Whether the profile for [role] already has the onboarding selfie. */
    suspend fun hasProfilePhoto(role: UserRole): Boolean

    /** `DELETE /me` — the whole account, in both roles. The session stops working with it. */
    suspend fun deleteAccount()
}

/** No backend in mock mode — every phone number is treated as a fresh sign-up. */
class MockUserRepository : UserRepository {
    override suspend fun getRoles(): List<UserRole> = emptyList()
    override suspend fun getId(): String = "1"
    override suspend fun setRole(role: UserRole) = Unit
    override suspend fun hasProfilePhoto(role: UserRole): Boolean = false
    override suspend fun deleteAccount() = Unit
}

class RemoteUserRepository(private val client: HttpClient) : UserRepository {
    override suspend fun getRoles(): List<UserRole> =
        client.get("/me").bodyOrThrow<MeResponse>().roles

    override suspend fun getId(): String = client.get("/me").bodyOrThrow<MeResponse>().id

    override suspend fun setRole(role: UserRole) {
        client.post("/me/role") { setBody(SetRoleRequest(role)) }.bodyOrThrow<MeResponse>()
    }

    override suspend fun hasProfilePhoto(role: UserRole): Boolean {
        val path = if (role == UserRole.COACH) "/me/coach-profile" else "/me/coachee-profile"
        return client.get(path).bodyOrThrow<ProfilePhotoResponse>().photoRef != null
    }

    override suspend fun deleteAccount() = client.delete("/me").throwOnError()
}
