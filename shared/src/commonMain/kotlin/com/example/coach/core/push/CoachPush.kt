package com.example.coach.core.push

import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.SavedSessions
import com.example.coach.core.network.NetworkConfig
import com.example.coach.core.network.RegisterPushDeviceRequest
import com.example.coach.core.network.throwOnError
import com.example.coach.core.session.AppVisibility
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.SessionState
import io.ktor.client.HttpClient
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kmp.push.Push
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch

/** Connects the reusable `:push` module to Coach's session and backend. One per process. */
class CoachPush(
    private val session: SessionManager,
    private val client: HttpClient,
    private val sessions: SavedSessions,
    private val bookings: BookingRepository,
    private val visibility: AppVisibility,
    private val scope: CoroutineScope
) {
    private var isStarted = false
    private var hasAsked = false

    /** Safe to call again when Android recreates the activity. */
    fun start() {
        if (isStarted || !NetworkConfig.useRemoteBackend) return
        isStarted = true
        Push.keepRegistered(scope, session.pushUserId()) { deviceId ->
            client.put("/me/push-device") { setBody(RegisterPushDeviceRequest(deviceId)) }.throwOnError()
        }
        scope.launch { sessions.reminders(session).collect(Push::schedule) }
        scope.launch { sessions.keepOtherRoleUpToDate(session, visibility, bookings) }
    }

    /**
     * Asks to show notifications, once per launch. For when someone signed in is on their home
     * screen: that is where being told about messages makes sense, and it covers nothing.
     */
    fun askPermission() {
        if (hasAsked || !isStarted) return
        hasAsked = true
        Push.requestPermission()
    }
}

/** Who gets this phone's notifications: null once signed out, and nothing while that isn't known. */
internal fun SessionManager.pushUserId(): Flow<String?> = state.transform {
    when (it) {
        is SessionState.Active -> emit(it.account.userId)
        SessionState.SignedOut -> emit(null)
        SessionState.NeedsRole, SessionState.Restoring, SessionState.Unavailable -> Unit
    }
}
