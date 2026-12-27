package com.example.coach.feature.sendinterest

import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Send Interest (lead-capture) screen.
 */
interface SendInterestContract {

    data class State(
        val coachId: String = "",
        val coachName: String = "",
        val availableServices: List<String> = emptyList(),
        val selectedService: String? = null,
        val message: String = "",
        /** What the form opened with, which is no loss. */
        val draft: String = "",
        val consentGiven: Boolean = true,
        val isSubmitting: Boolean = false,
        val isLoading: Boolean = true,
        /** Set when the coach couldn't be loaded, so there is nothing to send to yet. */
        val error: String? = null,
        val isConfirmingDiscard: Boolean = false
    ) {
        /** Leaving now would lose the message, or stop it halfway. */
        val shouldHandleBack: Boolean get() = isSubmitting || (message.isNotBlank() && message != draft)

        val canSubmit: Boolean
            get() = selectedService != null && message.isNotBlank() && consentGiven && !isSubmitting
    }

    sealed interface Intent {
        data class Load(val coachId: String, val draft: String = "") : Intent
        data object OnRetryClicked : Intent
        data class OnServiceSelected(val service: String) : Intent
        data class OnMessageChanged(val text: String) : Intent
        data object OnConsentToggled : Intent
        data object OnSubmitClicked : Intent
        data object OnBackClicked : Intent
        data object OnDiscardConfirmed : Intent
        data object OnDiscardDismissed : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
        data object NavigateBack : Effect
        data object NavigateToQueries : Effect
    }
}
