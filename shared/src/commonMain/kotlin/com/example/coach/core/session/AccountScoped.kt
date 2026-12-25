package com.example.coach.core.session

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Id of the person signed in as [role], or null whenever nobody is. */
fun SessionManager.userIdAs(role: UserRole): Flow<String?> = state
    .map { it.userIdAs(role) }
    .distinctUntilChanged()

private fun SessionState.userIdAs(role: UserRole): String? =
    (this as? SessionState.Active)?.account?.takeIf { it.role == role }?.userId

/** The signed-in person's data isn't available, so there is nothing to show and nothing safe to save over. */
class AccountDataException(cause: Throwable? = null) : Exception(cause) {
    override val message = "Couldn't load your account. Check your connection and try again."
}

/**
 * A value that belongs to whoever is signed in as [role]. It is fetched when
 * that person signs in and dropped when they leave, so repositories, which
 * live as long as the process, never show one person's data to the next.
 *
 * [value] is [empty] both before the fetch and after it failed. Saving a copy
 * of that would erase the real data, so [update] only works once a fetch for
 * this person has succeeded, and [awaitLoaded] tries again after a failure.
 */
class AccountScoped<T>(
    private val session: SessionManager,
    private val role: UserRole,
    private val empty: T,
    scope: CoroutineScope,
    private val fetch: suspend () -> T
) {
    private val _value = MutableStateFlow(empty)
    val value: StateFlow<T> = _value.asStateFlow()

    private var loadedFor: String? = null

    /** Guards [loadedFor] together with [_value]. */
    private val writes = Mutex()

    /** Held during a fetch, so callers that arrive meanwhile share its result. */
    private val fetching = Mutex()

    init {
        scope.launch {
            session.userIdAs(role).collectLatest { userId ->
                writes.withLock {
                    // awaitLoaded may have fetched for this person already.
                    if (loadedFor != userId) {
                        loadedFor = null
                        _value.value = empty
                    }
                }
                if (userId == null) return@collectLatest
                try {
                    load(userId)
                } catch (@Suppress("SwallowedException") e: AccountDataException) {
                    // Not marked as loaded, so awaitLoaded fetches again.
                }
            }
        }
    }

    /**
     * Suspends until [value] holds the current person's data, fetching it again
     * if that failed before. Returns at once if nobody is signed in as [role].
     *
     * @throws AccountDataException if it couldn't be fetched.
     */
    suspend fun awaitLoaded() {
        do {
            val userId = currentUserId() ?: return
            // Goes round again if the person changed during the fetch.
        } while (!load(userId))
    }

    /**
     * Runs [save] and keeps its result, unless the person changed in the meantime.
     *
     * @throws AccountDataException without running [save] if the current
     * person's data was never loaded.
     */
    suspend fun update(save: suspend () -> T) {
        val userId = currentUserId()
        if (userId == null || !isLoadedFor(userId)) throw AccountDataException()
        publish(userId, save())
    }

    private fun currentUserId(): String? = session.state.value.userIdAs(role)

    private suspend fun isLoadedFor(userId: String): Boolean = writes.withLock { loadedFor == userId }

    private suspend fun load(userId: String): Boolean = fetching.withLock {
        if (isLoadedFor(userId)) return true
        val fetched = try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AccountDataException(e)
        }
        publish(userId, fetched)
    }

    /** Returns false, leaving [value] alone, if [userId] is no longer the current person. */
    private suspend fun publish(userId: String, newValue: T): Boolean = writes.withLock {
        if (currentUserId() != userId) return false
        _value.value = newValue
        loadedFor = userId
        true
    }
}
