package com.example.coach.feature.sendinterest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.InterestRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.Category
import com.example.coach.core.model.Coach
import com.example.coach.core.network.ApiException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Always offered, so a coach who hasn't said what they teach can be asked too. */
internal const val GENERAL_ENQUIRY = "General enquiry"

internal const val MAX_MESSAGE_LENGTH = 200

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

    // A channel, because a tapped notification can cover the form while it is being
    // sent. The result then waits until the form is shown again.
    private val _effect = Channel<SendInterestContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val requestIds = RequestIds()

    /** Guards against re-loading when the route key re-composes but coachId is unchanged. */
    private var loadedCoachId: String? = null

    fun handleIntent(intent: SendInterestContract.Intent) {
        when (intent) {
            is SendInterestContract.Intent.Load -> {
                if (loadedCoachId != intent.coachId) {
                    loadedCoachId = intent.coachId
                    val draft = intent.draft.take(MAX_MESSAGE_LENGTH)
                    _state.update { it.copy(message = draft, draft = draft) }
                    load(intent.coachId)
                }
            }
            SendInterestContract.Intent.OnRetryClicked -> loadedCoachId?.let(::load)
            is SendInterestContract.Intent.OnServiceSelected -> {
                _state.update { it.copy(selectedService = intent.service) }
            }
            is SendInterestContract.Intent.OnMessageChanged -> {
                _state.update { it.copy(message = intent.text.take(MAX_MESSAGE_LENGTH)) }
            }
            SendInterestContract.Intent.OnConsentToggled -> {
                _state.update { it.copy(consentGiven = !it.consentGiven) }
            }
            SendInterestContract.Intent.OnSubmitClicked -> submit()
            SendInterestContract.Intent.OnBackClicked -> onBack()
            SendInterestContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                leave()
            }
            SendInterestContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun onBack() {
        val s = _state.value
        when {
            s.isSubmitting -> Unit
            s.shouldHandleBack -> _state.update { it.copy(isConfirmingDiscard = true) }
            else -> leave()
        }
    }

    private fun leave() {
        viewModelScope.launch { _effect.send(SendInterestContract.Effect.NavigateBack) }
    }

    private fun load(coachId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val coach = coachRepository.getCoachById(coachId)
                if (coach == null) {
                    _state.update { it.copy(isLoading = false, error = "This coach is no longer listed") }
                    return@launch
                }
                val services = coach.services(coachRepository.getCategories())
                _state.update {
                    it.copy(
                        isLoading = false,
                        coachId = coachId,
                        coachName = coach.name,
                        availableServices = services,
                        selectedService = services.first()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load this coach") }
            }
        }
    }

    /** What the coach can be asked about: their subject first, then its categories. */
    private fun Coach.services(categories: List<Category>): List<String> {
        val categoryNames = categoryIds.mapNotNull { id -> categories.find { it.id == id }?.name }
        return (listOfNotNull(subcategory) + categoryNames + GENERAL_ENQUIRY).distinct()
    }

    private fun submit() {
        val s = _state.value
        if (!s.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val requestId = requestIds.idFor(Triple(s.coachId, s.selectedService, s.message))
            try {
                interestRepository.submit(
                    coachId = s.coachId,
                    coachName = s.coachName,
                    serviceName = s.selectedService!!,
                    message = s.message,
                    consent = s.consentGiven,
                    requestId = requestId
                )
                requestIds.confirm(requestId)
                // Reset before navigating — the ViewModel instance can be reused on the
                // next visit (Activity-scoped fallback), so a stuck isSubmitting keeps
                // the button loading and a stale draft leaks into the next submission.
                _state.update { it.copy(isSubmitting = false, message = "") }
                _effect.send(
                    SendInterestContract.Effect.ShowSnackbar(
                        message = "Message sent to ${s.coachName}",
                        type = CoachSnackbarType.Success
                    )
                )
                _effect.send(SendInterestContract.Effect.NavigateToQueries)
            } catch (e: Exception) {
                _state.update { it.copy(isSubmitting = false) }
                _effect.send(
                    SendInterestContract.Effect.ShowSnackbar(
                        message = if ((e as? ApiException)?.isCoachNotAccepting == true) {
                            "${s.coachName} isn't accepting new coachees right now"
                        } else {
                            "Couldn't send your message. Try again."
                        },
                        type = CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
