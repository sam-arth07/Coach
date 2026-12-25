package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.ReviewRepository
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Coach Detail Screen (Playo-style revamp) implementing MVI.
 *
 * Koin wiring note: constructor now takes [ReviewRepository] — update the
 * existing `viewModelOf(::CoachDetailViewModel)` in AppModule.kt; Koin's
 * constructor injection resolves the extra parameter automatically as long as
 * MockReviewRepository (or a real impl) is bound to ReviewRepository in the
 * single appModule.
 */
class CoachDetailViewModel(
    private val coachRepository: CoachRepository,
    private val reviewRepository: ReviewRepository,
    private val bookingRepository: BookingRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CoachDetailContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachDetailContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var coachId: String? = null

    fun handleIntent(intent: CoachDetailContract.Intent) {
        when (intent) {
            is CoachDetailContract.Intent.Load -> {
                if (coachId != intent.coachId) {
                    coachId = intent.coachId
                    load(intent.coachId)
                } else {
                    refreshNextFreeTime(intent.coachId)
                }
            }
            CoachDetailContract.Intent.OnBookClicked ->
                leaveFor("Sign in to book a session", CoachDetailContract.Effect::NavigateToBookSession)
            // Both "Instant Connect" and "Add Note" navigate to the send-interest flow.
            CoachDetailContract.Intent.OnSendInterestClicked,
            CoachDetailContract.Intent.OnAddNoteClicked ->
                leaveFor("Sign in to message a coach", CoachDetailContract.Effect::NavigateToSendInterest)
            is CoachDetailContract.Intent.OnHeroPageChanged -> {
                _state.update { it.copy(heroPage = intent.page) }
            }
            CoachDetailContract.Intent.OnShareClicked -> {
                _state.update { it.copy(isShareSheetOpen = true) }
            }
            CoachDetailContract.Intent.OnShareSheetDismissed -> {
                _state.update { it.copy(isShareSheetOpen = false) }
            }
            CoachDetailContract.Intent.OnCopyLinkClicked -> {
                // Clipboard is already set by the Screen before firing this intent.
                _state.update { it.copy(isShareSheetOpen = false) }
                viewModelScope.launch {
                    _effect.emit(
                        CoachDetailContract.Effect.ShowSnackbar(
                            message = "Link copied",
                            type = CoachSnackbarType.Success
                        )
                    )
                }
            }
            CoachDetailContract.Intent.OnShareExternalClicked -> {
                // Platform share already triggered by the Screen.
                _state.update { it.copy(isShareSheetOpen = false) }
            }
            CoachDetailContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachDetailContract.Effect.NavigateBack)
                }
            }
            CoachDetailContract.Intent.Refresh -> {
                coachId?.let { load(it) }
            }
        }
    }

    /** Opens a screen about this coach. A guest has to sign in first, because the backend refuses them there. */
    private fun leaveFor(guestMessage: String, screen: (String) -> CoachDetailContract.Effect) {
        val id = coachId ?: return
        viewModelScope.launch {
            if (session.activeRole == UserRole.GUEST) {
                _effect.emit(CoachDetailContract.Effect.ShowSnackbar(guestMessage))
                _effect.emit(CoachDetailContract.Effect.NavigateToWelcome)
            } else {
                _effect.emit(screen(id))
            }
        }
    }

    /** For coming back to this page, where the time it showed may just have been booked. */
    private fun refreshNextFreeTime(coachId: String) {
        viewModelScope.launch {
            runCatching { bookingRepository.getFreeTimes(coachId).startsAtEpochMs }
                .onSuccess { times -> _state.update { it.copy(nextFreeTime = times.firstOrNull()) } }
        }
    }

    private fun load(coachId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val coach = coachRepository.getCoachById(coachId)
                val categoryNames = if (coach != null) {
                    val categories = coachRepository.getCategories()
                    coach.categoryIds.mapNotNull { id -> categories.find { it.id == id }?.name }
                } else {
                    emptyList()
                }
                val reviews = runCatching { reviewRepository.getReviewsForCoach(coachId) }
                    .getOrDefault(emptyList())
                // Without them the page still offers a message.
                val freeTimes = runCatching { bookingRepository.getFreeTimes(coachId).startsAtEpochMs }
                    .getOrDefault(emptyList())
                _state.update {
                    it.copy(
                        isLoading = false,
                        coach = coach,
                        nextFreeTime = freeTimes.firstOrNull(),
                        categoryNames = categoryNames,
                        reviews = reviews,
                        error = if (coach == null) "Coach not found" else null
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load this coach") }
            }
        }
    }
}
