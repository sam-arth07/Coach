package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.ProfileImageRepository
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
    private val profileImageRepository: ProfileImageRepository,
    session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(
        CoachDetailContract.State(isGuest = session.activeRole == UserRole.GUEST)
    )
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
                }
            }
            // Both "Instant Connect" and "Add Note" navigate to the send-interest flow.
            CoachDetailContract.Intent.OnSendInterestClicked,
            CoachDetailContract.Intent.OnAddNoteClicked -> {
                viewModelScope.launch {
                    val id = coachId ?: return@launch
                    _effect.emit(CoachDetailContract.Effect.NavigateToSendInterest(id))
                }
            }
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
                // Resolve portfolio refs to bytes for the hero carousel; unknown
                // refs are skipped so the gradient fallback still renders.
                val galleryImages = coach?.photoGallery.orEmpty()
                    .mapNotNull { ref -> profileImageRepository.load(ref) }
                _state.update {
                    it.copy(
                        isLoading = false,
                        coach = coach,
                        galleryImages = galleryImages,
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
