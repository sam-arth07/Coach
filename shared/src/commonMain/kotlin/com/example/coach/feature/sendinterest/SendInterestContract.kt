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
        val consentGiven: Boolean = true,
        val isSubmitting: Boolean = false,
        val isLoading: Boolean = true
    ) {
        val canSubmit: Boolean
            get() = selectedService != null && message.isNotBlank() && consentGiven && !isSubmitting
    }

    sealed interface Intent {
        data class Load(val coachId: String) : Intent
        data class OnServiceSelected(val service: String) : Intent
        data class OnMessageChanged(val text: String) : Intent
        data object OnConsentToggled : Intent
        data object OnSubmitClicked : Intent
        data object OnBackClicked : Intent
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
