package com.example.coach.core.session

import com.example.coach.core.auth.AuthClient
import com.example.coach.core.auth.AuthException
import com.example.coach.core.auth.AuthState
import com.example.coach.core.data.UserRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthClient(initial: AuthState = AuthState.SignedOut) : AuthClient {
    override val state = MutableStateFlow(initial)

    var failWith: String? = null
    var resendCount = 0
    var resendMillis = 0L
    var stateAfterRetry: AuthState? = null
    var signsInAs = AuthState.SignedIn("user-1", "+911111111111")

    private fun failIfAsked() {
        failWith?.let { throw AuthException(it) }
    }

    override suspend fun sendOtp(phoneNumber: String) = failIfAsked()

    override suspend fun resendOtp() {
        delay(resendMillis)
        failIfAsked()
        resendCount++
    }

    override suspend fun verifyOtp(code: String) {
        failIfAsked()
        state.value = signsInAs
    }

    override suspend fun signOut() {
        failIfAsked()
        state.value = AuthState.SignedOut
    }

    override suspend fun retryRestore() {
        stateAfterRetry?.let { state.value = it }
    }
}

class FakeUserRepository(
    var roles: List<UserRole> = emptyList(),
    var rolesWithPhoto: Set<UserRole> = emptySet()
) : UserRepository {
    var isOffline = false
    var callCount = 0

    private fun <T> respond(block: () -> T): T {
        callCount++
        if (isOffline) error("offline")
        return block()
    }

    override suspend fun getRoles(): List<UserRole> = respond { roles }
    override suspend fun getId(): String = respond { "1" }
    override suspend fun setRole(role: UserRole) = respond { roles = roles + role }
    override suspend fun hasProfilePhoto(role: UserRole): Boolean = respond { role in rolesWithPhoto }

    /** What deleting the account ends with; null when it works. */
    var deletionFailure: Exception? = null

    override suspend fun deleteAccount() = respond { deletionFailure?.let { throw it } ?: Unit }
}
