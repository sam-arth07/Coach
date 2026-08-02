package com.example.coach.feature.sendinterest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.InterestRepository
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Send Interest screen, implementing MVI via [SendInterestContract].
 *
 * Fetches the coach's subcategory and category display names to populate the
 * service chip row, then delegates submission to [InterestRepository].
 */
class SendInterestViewModel(
    private val coachRepository: CoachRepository,
    private val interestRepository: InterestRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SendInterestContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<SendInterestContract.Effect>()
    val effect = _effect.asSharedFlow()

    /** Guards against re-loading when the route key re-composes but coachId is unchanged. */
    private var loadedCoachId: String? = null

    fun handleIntent(intent: SendInterestContract.Intent) {
        when (intent) {
            is SendInterestContract.Intent.Load -> {
                if (loadedCoachId != intent.coachId) {
                    loadedCoachId = intent.coachId
                    load(intent.coachId)
                }
            }
            is SendInterestContract.Intent.OnServiceSelected -> {
                _state.update { it.copy(selectedService = intent.service) }
            }
            is SendInterestContract.Intent.OnMessageChanged -> {
                _state.update { it.copy(message = intent.text.take(200)) }
            }
            SendInterestContract.Intent.OnConsentToggled -> {
                _state.update { it.copy(consentGiven = !it.consentGiven) }
            }
            SendInterestContract.Intent.OnSubmitClicked -> submit()
            SendInterestContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(SendInterestContract.Effect.NavigateBack)
                }
            }
        }
    }

    private fun load(coachId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val coach = coachRepository.getCoachById(coachId)
                val services = if (coach != null) {
                    val categories = coachRepository.getCategories()
                    val categoryNames = coach.categoryIds.mapNotNull { id ->
                        categories.find { it.id == id }?.name
                    }
                    // Subcategory first, then category display names; deduplicate while preserving order
                    (listOfNotNull(coach.subcategory) + categoryNames).distinct()
                } else {
                    emptyList()
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        coachId = coachId,
                        coachName = coach?.name.orEmpty(),
                        availableServices = services,
                        selectedService = services.firstOrNull()
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
                _effect.emit(
                    SendInterestContract.Effect.ShowSnackbar(
                        message = e.message ?: "Couldn't load coach details",
                        type = CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    private fun submit() {
        val s = _state.value
        if (!s.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            try {
                interestRepository.submit(
                    coachId = s.coachId,
                    coachName = s.coachName,
                    serviceName = s.selectedService!!,
                    message = s.message,
                    consent = s.consentGiven
                )
                // Reset before navigating — the ViewModel instance can be reused on the
                // next visit (Activity-scoped fallback), so a stuck isSubmitting keeps
                // the button loading and a stale draft leaks into the next submission.
                _state.update { it.copy(isSubmitting = false, message = "") }
                _effect.emit(
                    SendInterestContract.Effect.ShowSnackbar(
                        message = "Interest sent to ${s.coachName}!",
                        type = CoachSnackbarType.Success
                    )
                )
                _effect.emit(SendInterestContract.Effect.NavigateToQueries)
            } catch (e: Exception) {
                _state.update { it.copy(isSubmitting = false) }
                _effect.emit(
                    SendInterestContract.Effect.ShowSnackbar(
                        message = "Failed to send interest. Please try again.",
                        type = CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
