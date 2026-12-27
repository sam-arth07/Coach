package com.example.coach.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Selfie Capture Screen implementing MVI.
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
            is SelfieCaptureContract.Intent.OnImageCaptured ->
                _state.update { it.copy(capturedPhotoBytes = intent.bytes) }
            SelfieCaptureContract.Intent.OnConfirmCapturedImage -> confirmCapturedImage()
            SelfieCaptureContract.Intent.OnRetakeClick -> _state.update { it.copy(capturedPhotoBytes = null) }
            SelfieCaptureContract.Intent.OnCaptureError -> emit(
                SelfieCaptureContract.Effect.ShowSnackbar(
                    "Couldn't take the photo. Please try again",
                    CoachSnackbarType.Error
                )
            )
            SelfieCaptureContract.Intent.OnBackClick -> onBack()
            SelfieCaptureContract.Intent.OnCancelDismissed -> _state.update { it.copy(isConfirmingCancel = false) }
            SelfieCaptureContract.Intent.OnCancelConfirmed -> {
                _state.update { it.copy(isConfirmingCancel = false) }
                emit(SelfieCaptureContract.Effect.NavigateBack)
            }
            SelfieCaptureContract.Intent.OnFinishClick -> finish()
        }
    }

    private fun emit(effect: SelfieCaptureContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    private fun onBack() {
        val state = _state.value
        when {
            state.isDone -> finish()
            // Leaving during the upload would still finish onboarding, on a screen that is gone.
            state.isLoading -> Unit
            else -> _state.update { it.copy(isConfirmingCancel = true) }
        }
    }

    // Only now, because the app asks to send notifications once onboarding is complete, and that
    // would cover the celebration.
    private fun finish() {
        session.completeOnboarding()
        emit(SelfieCaptureContract.Effect.CompleteOnboarding(_state.value.isCoach))
    }

    private fun confirmCapturedImage() {
        val bytes = _state.value.capturedPhotoBytes ?: return
        if (_state.value.isLoading || _state.value.isDone) return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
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

                session.saveOnboarded()

                val name = if (isCoach) coachProfileRepository.profile.value.name else coacheeProfileRepository.profile.value.name
                _state.update {
                    it.copy(
                        isLoading = false,
                        isDone = true,
                        isCoach = isCoach,
                        firstName = name.trim().substringBefore(' ')
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The photo stays on screen, so trying again is one tap.
                _state.update { it.copy(isLoading = false) }
                _effect.emit(
                    SelfieCaptureContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't upload your photo. Please try again",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
