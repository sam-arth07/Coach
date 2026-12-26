package com.example.coach.core.data

import com.example.coach.core.model.Coach
import com.example.coach.core.network.bodyOrThrow
import com.example.coach.core.network.throwOnError
import com.example.coach.core.session.AccountScoped
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.userIdAs
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.put
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The coaches a learner saved to compare or come back to. */
interface SavedCoachRepository {
    /** Last saved first. Empty for anyone who isn't signed in as a learner. */
    val saved: Flow<List<Coach>>

    /**
     * Saves [coach] or takes them off the list. [saved] changes at once, and back if this throws.
     * Leaving the screen doesn't stop it.
     */
    suspend fun setSaved(coach: Coach, isSaved: Boolean)

    /**
     * Fetches [saved] again, unless that was just done: a coach may have paused or changed
     * their price since. If this throws, [saved] stays as it was.
     */
    suspend fun refresh()
}

class MockSavedCoachRepository : SavedCoachRepository {
    override val saved = MutableStateFlow(emptyList<Coach>())

    override suspend fun setSaved(coach: Coach, isSaved: Boolean) {
        saved.update { it.with(coach, isSaved) }
    }

    override suspend fun refresh() = Unit
}

/** Opening the app or a coach right after the list has loaded doesn't need it again. */
private val FRESH_FOR = 30.seconds

class RemoteSavedCoachRepository(
    private val client: HttpClient,
    private val session: SessionManager,
    scope: CoroutineScope,
    private val timeSource: TimeSource = TimeSource.Monotonic
) : SavedCoachRepository {

    private class Change(val userId: String?, val coach: Coach, val isSaved: Boolean)

    private val account = AccountScoped(session, UserRole.COACHEE, emptyList<Coach>(), scope) { fetch() }

    private var fetchedAt: TimeMark? = null

    /** Taps the backend hasn't answered yet. */
    private val pending = MutableStateFlow(emptyList<Change>())

    /** One request at a time, so that quick taps arrive in their order. */
    private val sending = Mutex()

    override val saved: Flow<List<Coach>> =
        combine(account.value, pending, session.userIdAs(UserRole.COACHEE)) { coaches, changes, userId ->
            changes.filter { it.userId == userId }.fold(coaches) { list, change -> list.with(change.coach, change.isSaved) }
        }

    override suspend fun setSaved(coach: Coach, isSaved: Boolean) = withContext(NonCancellable) {
        val change = Change(session.account?.userId, coach, isSaved)
        pending.update { it + change }
        try {
            sending.withLock {
                account.awaitLoaded()
                // It waited for its turn, and must not end up on the next person's list.
                if (session.account?.userId != change.userId) return@withLock
                account.update {
                    val path = "/me/saved-coaches/${coach.id}"
                    (if (isSaved) client.put(path) else client.delete(path)).throwOnError()
                    account.value.value.with(coach, isSaved)
                }
            }
        } finally {
            pending.update { it - change }
        }
    }

    // In turn with the taps, or it could bring back what one of them just changed.
    override suspend fun refresh() = sending.withLock {
        account.awaitLoaded()
        val isRecent = fetchedAt?.let { it.elapsedNow() < FRESH_FOR } == true
        if (session.account?.role == UserRole.COACHEE && !isRecent) account.update { fetch() }
    }

    private suspend fun fetch(): List<Coach> =
        client.get("/me/saved-coaches").bodyOrThrow<List<Coach>>().also { fetchedAt = timeSource.markNow() }
}

private fun List<Coach>.with(coach: Coach, isSaved: Boolean): List<Coach> = when {
    !isSaved -> filterNot { it.id == coach.id }
    any { it.id == coach.id } -> this
    else -> listOf(coach) + this
}
