package com.example.coach.core.data

import com.example.coach.core.model.CoacheeProfile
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

/** 🔒 requires COACHEE role. Same eager-fetch-in-init shape as [RemoteCoachProfileRepository] — see its doc comment. */
class RemoteCoacheeProfileRepository(
    private val client: HttpClient,
    scope: CoroutineScope
) : CoacheeProfileRepository {

    private val _profile = MutableStateFlow(CoacheeProfile())
    override val profile: StateFlow<CoacheeProfile> = _profile.asStateFlow()

    private val firstLoad = CompletableDeferred<Unit>()

    init {
        scope.launch {
            runCatching { client.get("/me/coachee-profile").bodyOrThrow<CoacheeProfile>() }
                .onSuccess { _profile.value = it }
            firstLoad.complete(Unit)
        }
    }

    override suspend fun ensureLoaded() {
        firstLoad.await()
    }

    override suspend fun update(profile: CoacheeProfile) {
        val updated = client.put("/me/coachee-profile") { setBody(profile) }
            .bodyOrThrow<CoacheeProfile>()
        _profile.value = updated
    }
}
