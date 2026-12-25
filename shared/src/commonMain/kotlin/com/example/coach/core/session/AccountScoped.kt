package com.example.coach.core.session

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Id of the person signed in as [role], or null whenever nobody is. */
fun SessionManager.userIdAs(role: UserRole): Flow<String?> = state
    .map { it.userIdAs(role) }
    .distinctUntilChanged()

private fun SessionState.userIdAs(role: UserRole): String? =
    (this as? SessionState.Active)?.account?.takeIf { it.role == role }?.userId

/**
 * A value that belongs to whoever is signed in as [role]. It is fetched when
 * that person signs in and dropped when they leave, so repositories, which
 * live as long as the process, never show one person's data to the next.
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

    private val loadedFor = MutableStateFlow<String?>(null)

    init {
        scope.launch {
            session.userIdAs(role).collectLatest { userId ->
                loadedFor.value = null
                _value.value = empty
                if (userId == null) return@collectLatest
                try {
                    _value.value = fetch()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Stays empty, as before. Separate loading and failed
                    // states are a later step of the build plan.
                }
                loadedFor.value = userId
            }
        }
    }

    /** Suspends until the first fetch for the current person has finished. Returns at once if there is none. */
    suspend fun awaitLoaded() {
        combine(session.userIdAs(role), loadedFor) { userId, loaded -> userId == null || userId == loaded }
            .first { it }
    }

    /** Runs [save] and keeps its result, unless the person changed in the meantime. */
    suspend fun update(save: suspend () -> T) {
        val userId = session.state.value.userIdAs(role)
        val saved = save()
        if (userId != null && session.state.value.userIdAs(role) == userId) _value.value = saved
    }
}
