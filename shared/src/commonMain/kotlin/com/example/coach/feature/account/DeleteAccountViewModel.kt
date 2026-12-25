package com.example.coach.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.SessionManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel for deleting the account, implementing MVI via [DeleteAccountContract]. */
class DeleteAccountViewModel(private val session: SessionManager) : ViewModel() {

    private val _state = MutableStateFlow(DeleteAccountContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<DeleteAccountContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: DeleteAccountContract.Intent) {
        // Nothing takes back a deletion that is on its way.
        if (_state.value.isDeleting) return
        when (intent) {
            DeleteAccountContract.Intent.OnDeleteClicked -> _state.update { it.copy(isConfirming = true) }
            DeleteAccountContract.Intent.OnDeleteDismissed -> _state.update { it.copy(isConfirming = false) }
            DeleteAccountContract.Intent.OnDeleteConfirmed -> delete()
            DeleteAccountContract.Intent.OnBackClicked ->
                viewModelScope.launch { _effect.emit(DeleteAccountContract.Effect.NavigateBack) }
        }
    }

    // No navigation effect on success: App follows SessionManager.signOuts.
    private fun delete() {
        _state.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            try {
                session.deleteAccount()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                _effect.emit(
                    DeleteAccountContract.Effect.ShowSnackbar(
                        "Couldn't finish deleting your account. Check your connection and try again",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { DeleteAccountContract.State() }
            }
        }
    }
}
