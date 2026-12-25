package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.SessionManager
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Selfie Capture Screen implementing MVI with Peekaboo integration.
 */
class SelfieCaptureViewModel(
    private val session: SessionManager,
    private val profileImageRepository: ProfileImageRepository,
    private val coachProfileRepository: CoachProfileRepository,
    private val coacheeProfileRepository: CoacheeProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SelfieCaptureContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SelfieCaptureContract.Effect>()
    val effect = _effect.asSharedFlow()

    fun handleIntent(intent: SelfieCaptureContract.Intent) {
        when (intent) {
            SelfieCaptureContract.Intent.OnCaptureSelfieClick,
            SelfieCaptureContract.Intent.OnUploadFromGalleryClick -> {
                // Launchers are handled at the UI layer (Composable)
                // We don't set isLoading here to avoid getting stuck if the 
                // library or system picker doesn't return properly.
                // cameraState.isCapturing will handle the button state for camera.
                _state.update { it.copy(error = null) }
            }
            is SelfieCaptureContract.Intent.OnImageCaptured -> {
                processCapturedImage(intent.bytes)
            }
            SelfieCaptureContract.Intent.OnConfirmCapturedImage -> {
                confirmCapturedImage()
            }
            SelfieCaptureContract.Intent.OnRetakeClick -> {
                _state.update { it.copy(capturedPhotoBytes = null) }
            }
            SelfieCaptureContract.Intent.OnCancelClick -> {
                viewModelScope.launch {
                    _effect.emit(SelfieCaptureContract.Effect.NavigateBack)
                }
            }
            SelfieCaptureContract.Intent.OnCaptureCancelled -> {
                _state.update { it.copy(isLoading = false) }
                viewModelScope.launch {
                    _effect.emit(SelfieCaptureContract.Effect.ShowSnackbar("Capture cancelled", CoachSnackbarType.Warning))
                }
            }
            is SelfieCaptureContract.Intent.OnCaptureError -> {
                _state.update { it.copy(isLoading = false, error = intent.message) }
                viewModelScope.launch {
                    _effect.emit(SelfieCaptureContract.Effect.ShowSnackbar(intent.message, CoachSnackbarType.Error))
                }
            }
            SelfieCaptureContract.Intent.Refresh -> {
                _state.update { it.copy(isLoading = false, error = null) }
            }
        }
    }

    private fun processCapturedImage(bytes: ByteArray) {
        _state.update { 
            it.copy(
                capturedPhotoBytes = bytes,
                isLoading = false 
            ) 
        }
    }

    private fun confirmCapturedImage() {
        viewModelScope.launch {
            val bytes = _state.value.capturedPhotoBytes
            if (bytes == null) {
                _effect.emit(
                    SelfieCaptureContract.Effect.ShowSnackbar(
                        "No photo to upload — please retake your selfie.",
                        CoachSnackbarType.Error
                    )
                )
                return@launch
            }
            _state.update { it.copy(isLoading = true) }

            try {
                // Loaded first: the photo is added to the existing profile, and
                // there is no point uploading it if that can't be saved.
                val isCoach = session.activeRole == UserRole.COACH
                if (isCoach) coachProfileRepository.ensureLoaded() else coacheeProfileRepository.ensureLoaded()

                // Upload to the image store and hang the returned ref on the
                // role-appropriate profile — UI only ever consumes the ref.
                val ref = profileImageRepository.upload(bytes)
                if (isCoach) {
                    coachProfileRepository.update(
                        coachProfileRepository.profile.value.copy(photoRef = ref, photoDone = true)
                    )
                } else {
                    coacheeProfileRepository.update(
                        coacheeProfileRepository.profile.value.copy(photoRef = ref)
                    )
                }

                session.completeOnboarding()

                _effect.emit(SelfieCaptureContract.Effect.ShowSnackbar("Selfie verified successfully!", CoachSnackbarType.Success))
                _effect.emit(SelfieCaptureContract.Effect.CompleteOnboarding)

                // Keep the screen locked until the navigation effect above has been
                // consumed (emit suspends until collected); only then release the
                // loader so the screen isn't stuck if the user navigates back to it.
                _state.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
                _effect.emit(
                    SelfieCaptureContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't upload your selfie — try again",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
