package com.example.coach.core.data

import com.example.coach.core.model.CoacheeProfile
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.session.AccountScoped
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * 🔒 requires COACHEE role. The profile is fetched as soon as someone is signed
 * in with that role and dropped when they sign out — see [AccountScoped].
 * [ensureLoaded] lets callers that read `.value` synchronously await it.
 */
class RemoteCoacheeProfileRepository(
    private val client: HttpClient,
    session: SessionManager,
    scope: CoroutineScope
) : CoacheeProfileRepository {

    private val scoped = AccountScoped(session, UserRole.COACHEE, CoacheeProfile(), scope) {
        client.get("/me/coachee-profile").bodyOrThrow<CoacheeProfile>()
    }
    override val profile: StateFlow<CoacheeProfile> = scoped.value

    override suspend fun ensureLoaded() = scoped.awaitLoaded()

    override suspend fun update(profile: CoacheeProfile) = scoped.update {
        client.put("/me/coachee-profile") { setBody(profile) }.bodyOrThrow<CoacheeProfile>()
    }
}
