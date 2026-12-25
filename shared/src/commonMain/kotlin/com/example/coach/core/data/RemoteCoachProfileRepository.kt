package com.example.coach.core.data

import com.example.coach.core.model.CoachProfile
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
 * 🔒 requires COACH role. The profile is fetched as soon as someone is signed
 * in with that role and dropped when they sign out — see [AccountScoped].
 * [ensureLoaded] lets callers that read `.value` synchronously await it.
 */
class RemoteCoachProfileRepository(
    private val client: HttpClient,
    session: SessionManager,
    scope: CoroutineScope
) : CoachProfileRepository {

    private val scoped = AccountScoped(session, UserRole.COACH, CoachProfile(), scope) {
        fetch()
    }
    override val profile: StateFlow<CoachProfile> = scoped.value

    private suspend fun fetch() = client.get("/me/coach-profile").bodyOrThrow<CoachProfile>()

    override suspend fun ensureLoaded() = scoped.awaitLoaded()

    override suspend fun reload() = scoped.update { fetch() }

    override suspend fun update(profile: CoachProfile) = scoped.update {
        client.put("/me/coach-profile") { setBody(profile) }.bodyOrThrow<CoachProfile>()
    }
}
