package com.example.coach.core.data

import com.example.coach.core.model.CoachProfile
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 🔒 requires COACH role. `GET /me/coach-profile` has no separate "load"
 * entry point in the [CoachProfileRepository] contract (it's a StateFlow
 * property), so the initial fetch is kicked off eagerly here in [init] and
 * [ensureLoaded] lets callers that read `.value` synchronously await it.
 */
class RemoteCoachProfileRepository(
    private val client: HttpClient,
    scope: CoroutineScope
) : CoachProfileRepository {

    private val _profile = MutableStateFlow(CoachProfile())
    override val profile: StateFlow<CoachProfile> = _profile.asStateFlow()

    private val firstLoad = CompletableDeferred<Unit>()

    init {
        scope.launch {
            runCatching { client.get("/me/coach-profile").bodyOrThrow<CoachProfile>() }
                .onSuccess { _profile.value = it }
            firstLoad.complete(Unit)
        }
    }

    override suspend fun ensureLoaded() {
        firstLoad.await()
    }

    override suspend fun update(profile: CoachProfile) {
        val updated = client.put("/me/coach-profile") { setBody(profile) }
            .bodyOrThrow<CoachProfile>()
        _profile.value = updated
    }
}
