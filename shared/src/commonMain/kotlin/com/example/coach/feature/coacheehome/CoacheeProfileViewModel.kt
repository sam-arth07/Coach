package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthException
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.AccountDataException
import com.example.coach.core.session.SessionManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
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
            CoacheeProfileContract.Intent.Load -> loadOnce()
            CoacheeProfileContract.Intent.Retry -> load()
            is CoacheeProfileContract.Intent.OnNameChanged -> {
                _state.update { it.copy(nameDraft = intent.name.take(50)) }
            }
            is CoacheeProfileContract.Intent.OnLocationChanged -> {
                _state.update { it.copy(locationDraft = intent.location.take(80)) }
            }
            is CoacheeProfileContract.Intent.OnGoalChanged -> _state.update { it.copy(goalDraft = intent.goal) }
            CoacheeProfileContract.Intent.OnSaveClicked -> save()
            is CoacheeProfileContract.Intent.OnPhotoPicked -> uploadPhoto(intent.image)
            CoacheeProfileContract.Intent.OnBackClicked -> leaveOrAsk()
            CoacheeProfileContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                navigateBack()
            }
            CoacheeProfileContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
            is CoacheeProfileContract.Intent.AccountIntent -> handleAccountIntent(intent)
        }
    }

    private fun handleAccountIntent(intent: CoacheeProfileContract.Intent.AccountIntent) {
        when (intent) {
            CoacheeProfileContract.Intent.OnSignOutClicked -> _state.update { it.copy(isSignOutDialogOpen = true) }
            CoacheeProfileContract.Intent.OnSignOutDismissed -> _state.update { it.copy(isSignOutDialogOpen = false) }
            CoacheeProfileContract.Intent.OnSignOutConfirmed -> signOut()
            CoacheeProfileContract.Intent.OnBecomeCoachClicked -> {
                viewModelScope.launch { _effect.emit(CoacheeProfileContract.Effect.NavigateToWelcome) }
            }
            CoacheeProfileContract.Intent.OnDeleteAccountClicked -> {
                viewModelScope.launch { _effect.emit(CoacheeProfileContract.Effect.NavigateToDeleteAccount) }
            }
        }
    }

    private fun loadOnce() {
        if (loaded) return
        loaded = true
        load()
    }

    private fun leaveOrAsk() {
        if (_state.value.hasUnsavedChanges) {
            _state.update { it.copy(isConfirmingDiscard = true) }
        } else {
            navigateBack()
        }
    }

    private fun navigateBack() {
        viewModelScope.launch { _effect.emit(CoacheeProfileContract.Effect.NavigateBack) }
    }

    // Only becomes the profile photo on "Save", like every other field here.
    private fun uploadPhoto(image: ByteArray) {
        if (_state.value.isUploadingPhoto) return
        viewModelScope.launch {
            _state.update { it.copy(isUploadingPhoto = true) }
            try {
                val ref = profileImageRepository.upload(image)
                _state.update { it.copy(photoRef = ref) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    CoacheeProfileContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't upload photo",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isUploadingPhoto = false) }
            }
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
                    photoRef = profile.photoRef,
                    phone = session.account?.phoneNumber,
                    nameDraft = profile.name,
                    locationDraft = profile.location,
                    goalDraft = profile.goal
                )
            }
            _state.update { it.copy(saved = it.draft) }
        }
    }

    private fun save() {
        val s = _state.value
        if (!s.canSave) return
        val draft = s.draft
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            try {
                profileRepository.update(draft)
                // The screen stays open. What was typed in the meantime still has to be saved.
                _state.update { it.copy(isSaving = false, saved = draft) }
                _effect.emit(
                    CoacheeProfileContract.Effect.ShowSnackbar("Profile saved", CoachSnackbarType.Success)
                )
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
