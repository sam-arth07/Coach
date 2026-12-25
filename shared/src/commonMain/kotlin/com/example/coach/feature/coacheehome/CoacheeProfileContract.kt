package com.example.coach.feature.coacheehome

import com.example.coach.core.model.CoacheeProfile
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the coachee's own profile screen — identity basics with
 * inline editing (no separate edit screen needed at this size).
 */
interface CoacheeProfileContract {
    data class State(
        val photoRef: String? = null,
        val isUploadingPhoto: Boolean = false,
        val phone: String? = null,
        val nameDraft: String = "",
        val locationDraft: String = "",
        val isSaving: Boolean = false,
        val isLoading: Boolean = true,
        val error: String? = null,
        val isSignOutDialogOpen: Boolean = false,
        val isSigningOut: Boolean = false,
        /** The form as it was filled in from the saved profile; null until then. */
        val saved: CoacheeProfile? = null,
        val isConfirmingDiscard: Boolean = false
    ) {
        val draft: CoacheeProfile
            get() = CoacheeProfile(name = nameDraft.trim(), photoRef = photoRef, location = locationDraft.trim())

        /** Includes a photo that is still uploading. */
        val hasUnsavedChanges: Boolean get() = saved != null && (isUploadingPhoto || draft != saved)

        val canSave: Boolean
            get() = hasUnsavedChanges && nameDraft.isNotBlank() && !isUploadingPhoto && !isSaving && !isLoading && error == null
    }

    sealed interface Intent {
        data object Load : Intent
        data object Retry : Intent
        data class OnNameChanged(val name: String) : Intent
        data class OnLocationChanged(val location: String) : Intent
        class OnPhotoPicked(val image: ByteArray) : Intent
        data object OnSaveClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
        data object OnSignOutClicked : Intent
        data object OnSignOutConfirmed : Intent
        data object OnSignOutDismissed : Intent
        data object OnDeleteAccountClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data object NavigateToDeleteAccount : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
