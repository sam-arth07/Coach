package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthException
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.AccountDataException
import com.example.coach.core.session.SessionManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the coachee's own profile screen implementing MVI.
 */
class CoacheeProfileViewModel(
    private val profileRepository: CoacheeProfileRepository,
    private val profileImageRepository: ProfileImageRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CoacheeProfileContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoacheeProfileContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loaded = false

    fun handleIntent(intent: CoacheeProfileContract.Intent) {
        when (intent) {
            CoacheeProfileContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    load()
                }
            }
            CoacheeProfileContract.Intent.Retry -> load()
            is CoacheeProfileContract.Intent.OnNameChanged -> {
                _state.update { it.copy(nameDraft = intent.name.take(50)) }
            }
            is CoacheeProfileContract.Intent.OnLocationChanged -> {
                _state.update { it.copy(locationDraft = intent.location.take(80)) }
            }
            CoacheeProfileContract.Intent.OnSaveClicked -> save()
            CoacheeProfileContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoacheeProfileContract.Effect.NavigateBack)
                }
            }
            CoacheeProfileContract.Intent.OnSignOutClicked -> _state.update { it.copy(isSignOutDialogOpen = true) }
            CoacheeProfileContract.Intent.OnSignOutDismissed -> _state.update { it.copy(isSignOutDialogOpen = false) }
            CoacheeProfileContract.Intent.OnSignOutConfirmed -> signOut()
        }
    }

    // No navigation effect on success: App follows SessionManager.signOuts, which
    // also covers a session that ends on its own.
    private fun signOut() {
        if (_state.value.isSigningOut) return
        viewModelScope.launch {
            _state.update { it.copy(isSignOutDialogOpen = false, isSigningOut = true) }
            try {
                session.signOut()
            } catch (e: AuthException) {
                _effect.emit(CoacheeProfileContract.Effect.ShowSnackbar(e.message, CoachSnackbarType.Error))
            } finally {
                _state.update { it.copy(isSigningOut = false) }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                profileRepository.ensureLoaded()
            } catch (e: AccountDataException) {
                _state.update { it.copy(isLoading = false, error = e.message) }
                return@launch
            }
            val profile = profileRepository.profile.value
            _state.update {
                it.copy(
                    isLoading = false,
                    phone = session.account?.phoneNumber,
                    nameDraft = profile.name,
                    locationDraft = profile.location
                )
            }
            profile.photoRef?.let { ref ->
                val bytes = runCatching { profileImageRepository.load(ref) }.getOrNull()
                _state.update { it.copy(photoBytes = bytes) }
            }
        }
    }

    private fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                profileRepository.update(
                    profileRepository.profile.value.copy(
                        name = s.nameDraft.trim(),
                        location = s.locationDraft.trim()
                    )
                )
                _state.update { it.copy(isSaving = false) }
                _effect.emit(
                    CoacheeProfileContract.Effect.ShowSnackbar("Profile saved", CoachSnackbarType.Success)
                )
                _effect.emit(CoacheeProfileContract.Effect.NavigateBack)
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _effect.emit(
                    CoacheeProfileContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't save profile",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
