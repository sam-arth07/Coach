package com.example.coach.core.session

import com.example.coach.core.auth.AuthClient
import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.UserRepository
import com.example.coach.core.network.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A signed-in person acting in one role. [role] is never [UserRole.GUEST]. */
data class Account(
    val userId: String,
    val phoneNumber: String?,
    val role: UserRole,
    /** False until the onboarding selfie is saved on the profile for [role]. */
    val isOnboarded: Boolean
)

sealed interface SessionState {
    /** Working out who is signed in. */
    data object Restoring : SessionState

    /** Couldn't find out, usually because the phone is offline. [SessionManager.retry] tries again. */
    data object Unavailable : SessionState

    data object SignedOut : SessionState

    /** Signed in, but the account has no role, or has both and none was picked on this phone. */
    data object NeedsRole : SessionState

    data class Active(val account: Account) : SessionState
}

enum class SignOutReason { Requested, Expired, AccountDeleted }

/**
 * The single owner of "who is using the app". Clerk decides whether there is a
 * session, our backend decides which roles the account has, and this class
 * combines the two, remembers the answer across launches, and forgets it on
 * sign-out. Everything that shows or caches per-person data follows [state].
 */
class SessionManager(
    private val authClient: AuthClient,
    private val userRepository: UserRepository,
    private val store: SessionStore,
    scope: CoroutineScope
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Restoring)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    // A channel, not a shared flow: a session that ends while no screen is
    // collecting is still delivered once the app is back in front.
    private val _signOuts = Channel<SignOutReason>(Channel.BUFFERED)

    /** Emits each time a signed-in session ends. Meant for one collector, the navigation root. */
    val signOuts: Flow<SignOutReason> = _signOuts.receiveAsFlow()

    private val _roleSwitches = Channel<Account>(Channel.BUFFERED)

    /**
     * Emits when someone already using the app in one role moves to the other. The
     * screens of the old role no longer apply, whichever one is open by then. Meant
     * for one collector, the navigation root.
     */
    val roleSwitches: Flow<Account> = _roleSwitches.receiveAsFlow()

    /** Role tapped on the Welcome screen, kept until sign-in is done and it can be saved. */
    private var pendingRole: UserRole? = null

    /** Why the session is about to end, while this phone is the one ending it. */
    private var endingBecause: SignOutReason? = null

    private val attempts = MutableStateFlow(0)

    val account: Account? get() = (_state.value as? SessionState.Active)?.account

    /** The role to show the app in, including [UserRole.GUEST]. Null before one is chosen. */
    val activeRole: UserRole? get() = account?.role ?: pendingRole

    init {
        scope.launch {
            combine(authClient.state, attempts) { auth, _ -> auth }.collectLatest(::onAuthState)
        }
    }

    private suspend fun onAuthState(auth: AuthState) {
        when (auth) {
            // Clerk goes back through these two while it refreshes in the
            // background. They only mean something while nothing is known yet.
            AuthState.Restoring ->
                if (_state.value == SessionState.Unavailable) _state.value = SessionState.Restoring
            AuthState.Unavailable ->
                if (_state.value == SessionState.Restoring) _state.value = SessionState.Unavailable

            AuthState.SignedOut -> onSignedOut()
            is AuthState.SignedIn -> onSignedIn(auth)
        }
    }

    private fun onSignedOut() {
        val hadSession = store.load() != null ||
            _state.value is SessionState.Active ||
            _state.value == SessionState.NeedsRole
        val reason = endingBecause ?: SignOutReason.Expired
        endingBecause = null
        store.clear()
        if (hadSession) pendingRole = null
        _state.value = SessionState.SignedOut
        if (hadSession) _signOuts.trySend(reason)
    }

    private suspend fun onSignedIn(auth: AuthState.SignedIn) {
        val current = account
        if (current?.userId == auth.userId) {
            setActive(current.copy(phoneNumber = auth.phoneNumber))
            return
        }
        val record = store.load()?.takeIf { it.userId == auth.userId }
        if (record != null) {
            setActive(Account(auth.userId, auth.phoneNumber, record.role, record.isOnboarded))
            return
        }
        _state.value = SessionState.Restoring
        try {
            val roles = userRepository.getRoles()
            val role = pendingRole?.takeIf { it != UserRole.GUEST } ?: roles.singleOrNull()
            if (role == null) {
                _state.value = SessionState.NeedsRole
            } else {
                setActive(loadAccount(auth.userId, auth.phoneNumber, role, roles))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("SwallowedException") e: Exception) {
            _state.value = SessionState.Unavailable
        }
    }

    private suspend fun loadAccount(
        userId: String,
        phoneNumber: String?,
        role: UserRole,
        existingRoles: List<UserRole>
    ): Account {
        if (role !in existingRoles) userRepository.setRole(role)
        return Account(userId, phoneNumber, role, isOnboarded = userRepository.hasProfilePhoto(role))
    }

    private fun setActive(account: Account) {
        store.save(SessionRecord(account.userId, account.role, account.isOnboarded))
        pendingRole = null
        _state.value = SessionState.Active(account)
    }

    /**
     * Picks the role to use the app in. When someone is already signed in this
     * switches (or adds) the role on their account, so they are not asked for a
     * phone code again. Otherwise the choice is saved when sign-in completes.
     *
     * @throws Exception if the account couldn't be updated.
     */
    suspend fun selectRole(role: UserRole) {
        val auth = authClient.state.value as? AuthState.SignedIn
        if (auth == null || role == UserRole.GUEST) {
            pendingRole = role
            return
        }
        val previousRole = account?.role
        if (previousRole == role) return
        val switched = loadAccount(auth.userId, auth.phoneNumber, role, userRepository.getRoles())
        // The session may have ended during those calls.
        if ((authClient.state.value as? AuthState.SignedIn)?.userId == auth.userId) {
            setActive(switched)
            if (previousRole != null) _roleSwitches.trySend(switched)
        }
    }

    /** Like [selectRole] for someone signed in, but never adds a role: without it on the account, nothing changes. */
    suspend fun switchToExistingRole(role: UserRole) {
        if (role in userRepository.getRoles()) selectRole(role)
    }

    /** Suspends until a sign-in that has just succeeded is turned into an account, or fails to be. */
    suspend fun awaitSignedIn(): SessionState = state.first {
        it is SessionState.Active || it == SessionState.NeedsRole || it == SessionState.Unavailable
    }

    /**
     * Remembers for the next launch that onboarding is over, while the app is still celebrating
     * that. [completeOnboarding] tells everyone else.
     */
    fun saveOnboarded() {
        account?.let { store.save(SessionRecord(it.userId, it.role, isOnboarded = true)) }
    }

    /** Call once the onboarding selfie is saved on the profile. */
    fun completeOnboarding() {
        account?.let { setActive(it.copy(isOnboarded = true)) }
    }

    /** Leaves [SessionState.Unavailable] by asking again. */
    suspend fun retry() {
        _state.value = SessionState.Restoring
        if (authClient.state.value !is AuthState.SignedIn) {
            try {
                authClient.retryRestore()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                // The auth state still says Unavailable; it is re-read below.
            }
        }
        attempts.update { it + 1 }
    }

    /**
     * Ends the session on this phone. [signOuts] then takes the app back to the start.
     *
     * @throws com.example.coach.core.auth.AuthException if it couldn't be ended.
     */
    suspend fun signOut() = endSession(SignOutReason.Requested) { authClient.signOut() }

    /**
     * Deletes the account for good and ends the session, see [signOut].
     *
     * @throws Exception if it couldn't be deleted. Calling this again is safe, also
     * when the account was deleted but the answer didn't arrive.
     */
    suspend fun deleteAccount() = endSession(SignOutReason.AccountDeleted) {
        try {
            userRepository.deleteAccount()
        } catch (e: ApiException) {
            // An earlier attempt worked, but its answer got lost.
            if (!(e.isUnauthorized && e.isAccountDeleted)) throw e
        }
        authClient.signOut()
    }

    private suspend fun endSession(reason: SignOutReason, end: suspend () -> Unit) {
        endingBecause = reason
        try {
            // Leaving the screen must not stop this halfway.
            withContext(NonCancellable) { end() }
        } catch (e: Throwable) {
            endingBecause = null
            throw e
        }
    }
}
