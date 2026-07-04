package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.UserSessionRepository
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.delay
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
    private val session: UserSessionRepository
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
            _state.update { it.copy(isLoading = true) }

            // Simulate secure processing/upload
            delay(1500)

            _effect.emit(SelfieCaptureContract.Effect.ShowSnackbar("Selfie verified successfully!", CoachSnackbarType.Success))
            val role = session.activeRole.value ?: UserRole.COACHEE
            _effect.emit(SelfieCaptureContract.Effect.CompleteOnboarding(role))

            // Keep the screen locked until the navigation effect above has been
            // consumed (emit suspends until collected); only then release the
            // loader so the screen isn't stuck if the user navigates back to it.
            _state.update { it.copy(isLoading = false) }
        }
    }
}
